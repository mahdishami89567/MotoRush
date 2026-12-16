package com.example

import com.example.data.LevelRecord
import com.example.data.PlayerProgress
import com.example.entities.BikeCustomization
import com.example.entities.BikeUpgrades
import com.example.entities.BodySkinStyle
import com.example.entities.Coin
import com.example.entities.CustomizationCatalog
import com.example.entities.Motorcycle
import com.example.entities.MotorcycleCatalog
import com.example.entities.Obstacle
import com.example.entities.ObstacleType
import com.example.entities.SpeedEffectStyle
import com.example.entities.TireTrailStyle
import com.example.entities.UpgradeCategory
import com.example.levels.LevelDefinitions
import com.example.levels.LevelEnvironment
import com.example.levels.LevelManager
import com.example.physics.CollisionDetector
import com.example.physics.MotorcyclePhysics
import com.example.physics.PhysicsStepResult
import com.example.physics.TerrainPhysics
import com.example.systems.AchievementManager
import com.example.systems.CoinManager
import com.example.systems.MissionManager
import com.example.systems.RewardManager
import com.example.systems.ScoreManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotoRushUnitTest {

    @Test
    fun all30LevelsAreValidAndSpan6Environments() {
        val levels = LevelDefinitions.allLevels
        assertEquals(30, levels.size)
        val envs = levels.map { it.environment }.toSet()
        assertEquals(LevelEnvironment.entries.toSet(), envs)

        for (i in levels.indices) {
            val lvl = levels[i]
            assertEquals(i + 1, lvl.levelNumber)
            assertTrue(lvl.finishX > 50f)
            assertTrue(lvl.terrainX.size >= 10)
            assertEquals(lvl.terrainX.size, lvl.terrainY.size)
            for (j in 1 until lvl.terrainX.size) {
                assertTrue("Level ${lvl.levelNumber} terrain X must increase", lvl.terrainX[j] > lvl.terrainX[j - 1])
            }
            assertTrue("Level ${lvl.levelNumber} should have coins", lvl.coins.isNotEmpty())
        }
    }

    @Test
    fun all12InspiredBikesExistWithDistinctSoundProfilesAndUpgradesImproveStats() {
        assertTrue(MotorcycleCatalog.bikes.size >= 12)
        val distinctIds = MotorcycleCatalog.bikes.map { it.id }.toSet()
        assertEquals(MotorcycleCatalog.bikes.size, distinctIds.size)
        val soundProfiles = MotorcycleCatalog.bikes.map { it.soundProfile }.toSet()
        assertTrue("Multiple engine sound profiles must be represented", soundProfiles.size >= 5)

        val starter = MotorcycleCatalog.bikes.first()
        val baseStats = starter.computeEffectiveStats(BikeUpgrades())
        var up = BikeUpgrades()
        repeat(8) {
            up = up.withUpgraded(UpgradeCategory.ENGINE)
                .withUpgraded(UpgradeCategory.ACCELERATION)
                .withUpgraded(UpgradeCategory.BRAKES)
                .withUpgraded(UpgradeCategory.SUSPENSION)
                .withUpgraded(UpgradeCategory.AIR_CONTROL)
        }
        assertEquals(BikeUpgrades.MAX_UPGRADE_LEVEL, up.engine)
        assertEquals(BikeUpgrades.MAX_UPGRADE_LEVEL, up.airControl)

        val maxedStats = starter.computeEffectiveStats(up)
        assertTrue(maxedStats.maxSpeedMps > baseStats.maxSpeedMps)
        assertTrue(maxedStats.accelerationMps2 > baseStats.accelerationMps2)
        assertTrue(maxedStats.brakeDecelMps2 > baseStats.brakeDecelMps2)
        assertTrue(maxedStats.suspensionDamping > baseStats.suspensionDamping)
        assertTrue(maxedStats.airTorqueRadPerSec2 > baseStats.airTorqueRadPerSec2)

        UpgradeCategory.entries.forEach { cat ->
            val before = starter.ratingWithUpgrades(cat, BikeUpgrades())
            val after = starter.ratingWithUpgrades(cat, BikeUpgrades().withUpgraded(cat))
            assertTrue("Before->After rating for $cat must increase", after > before)
        }
    }

    @Test
    fun customizationCatalogAndPlayerProgressionXpWorkCorrectly() {
        assertTrue(CustomizationCatalog.bodyColors.size >= 6)
        assertTrue(CustomizationCatalog.rimColors.size >= 4)
        assertTrue(CustomizationCatalog.riderOutfits.size >= 4)
        assertTrue(CustomizationCatalog.helmets.size >= 4)
        assertTrue(BodySkinStyle.entries.size >= 4)
        assertTrue(TireTrailStyle.entries.size >= 4)
        assertTrue(SpeedEffectStyle.entries.size >= 4)

        val starter = PlayerProgress()
        assertEquals(1, starter.playerLevel())
        assertTrue(starter.unlockedCustomItems.containsAll(PlayerProgress.defaultUnlockedCustomItems()))

        val veteran = starter.copy(
            totalLevelsCompleted = 10,
            totalStunts = 25,
            totalCoinsCollected = 150,
            totalDistanceMeters = 3600f,
            levelRecords = mapOf(1 to LevelRecord(1, completed = true, stars = 3)),
        )
        assertTrue(veteran.totalXp() > starter.totalXp())
        assertTrue(veteran.playerLevel() > 1)
    }

    @Test
    fun motorcyclePhysicsAcceleratesAndFlipsInAir() {
        val level1 = LevelManager.getLevel(1)
        val terrain = TerrainPhysics(level1)
        val physics = MotorcyclePhysics(terrain)
        val bike = Motorcycle()
        bike.reset(0f, 0f, MotorcycleCatalog.bikes.first(), BikeUpgrades(), BikeCustomization())

        // Drive forward for 1.5 seconds on flat tutorial start
        repeat(90) {
            physics.step(bike, emptyList(), throttleInput = 1f, brakeInput = 0f, airTiltInput = 0f, controlSensitivity = 1f, dt = 1f / 60f)
        }
        assertTrue("Bike should accelerate forward", bike.x > 6f && bike.vx > 8f)

        // Simulate airborne backflip rotation
        bike.y = 12f
        bike.vy = 6f
        bike.isAirborne = true
        bike.rearWheel.isGrounded = false
        bike.frontWheel.isGrounded = false
        val startAngle = bike.angleRad
        repeat(50) {
            physics.step(bike, emptyList(), throttleInput = 1f, brakeInput = 0f, airTiltInput = 1f, controlSensitivity = 1f, dt = 1f / 60f)
        }
        assertTrue("Bike should rotate counter-clockwise for backflip", bike.angleRad > startAngle + 2.5f)
    }

    @Test
    fun collisionDetectorCollectsCoinsDetectsHazardsAndFinish() {
        val level1 = LevelManager.getLevel(1)
        val terrain = TerrainPhysics(level1)
        val detector = CollisionDetector()
        val bike = Motorcycle()
        bike.reset(5f, 0f, MotorcycleCatalog.bikes.first(), BikeUpgrades(), BikeCustomization())

        val coin = Coin(x = 5.2f, y = 0.6f, value = 5)
        val saw = Obstacle(ObstacleType.SPINNING_SAW, baseX = 50f, baseY = 2f, width = 1.3f, height = 1.3f)
        val events = detector.check(bike, level1, terrain, listOf(coin), listOf(saw), 0f, 0f)
        assertEquals(1, events.collectedCoins.size)
        assertTrue(coin.collected)
        assertFalse(events.crashed)
        assertFalse(events.reachedFinish)

        // Cross finish line on ground surface
        bike.x = level1.finishX + 0.5f
        bike.y = terrain.sampleTerrainOnly(bike.x).y + 0.5f
        bike.updateWheelWorldPositions()
        val finishEvents = detector.check(bike, level1, terrain, emptyList(), emptyList(), 0f, 0f)
        assertTrue(finishEvents.reachedFinish)
    }

    @Test
    fun levelManagerCalculates1To3StarsProperly() {
        val lvl = LevelManager.getLevel(1)
        assertEquals(3, LevelManager.calculateStars(lvl, lvl.targetTimeSec * 0.85f, 10, 10, 2, 0))
        assertEquals(2, LevelManager.calculateStars(lvl, lvl.targetTimeSec * 1.1f, 5, 10, 1, 1))
        assertEquals(1, LevelManager.calculateStars(lvl, lvl.targetTimeSec * 2.0f, 0, 10, 0, 1))
    }

    @Test
    fun scoreManagerCalculatesStuntsAndCombos() {
        val sm = ScoreManager()
        val banners1 = sm.evaluateLanding(
            PhysicsStepResult(
                landedThisFrame = true,
                completedBackflips = 1,
                isPerfectLandingAngle = true,
                completedAirTimeSec = 1.1f,
                completedJumpDistM = 12.5f,
            )
        )
        assertTrue(banners1.any { it.title.contains("BACKFLIP") })
        assertTrue(banners1.any { it.title.contains("PERFECT LANDING") })
        assertTrue(sm.score >= 370)
        assertTrue(sm.stuntBonusCoins > 0)

        // Second consecutive landing triggers combo multiplier
        val banners2 = sm.evaluateLanding(
            PhysicsStepResult(
                landedThisFrame = true,
                completedFrontflips = 1,
                completedAirTimeSec = 0.9f,
            )
        )
        assertTrue(banners2.any { it.title.contains("COMBO x2") })
    }

    @Test
    fun coinManagerPreventsNegativeBalance() {
        assertNull(CoinManager.spend(100, 150))
        assertEquals(50, CoinManager.spend(200, 150))
        assertEquals(250, CoinManager.credit(200, 50))
    }

    @Test
    fun rewardManagerPreventsDuplicateDailyClaimAndAwardsDay7Milestone() {
        val initial = PlayerProgress(coins = 100)
        val day = 20100L
        assertTrue(RewardManager.canClaimToday(initial, day))

        val firstClaim = RewardManager.claimDailyReward(initial, day)
        assertNotNull(firstClaim)
        val (afterDay1, coinsDay1) = firstClaim!!
        assertEquals(175, afterDay1.coins)
        assertEquals(75, coinsDay1)
        assertEquals(1, afterDay1.dailyStreak)

        // Same day duplicate must fail
        assertFalse(RewardManager.canClaimToday(afterDay1, day))
        assertNull(RewardManager.claimDailyReward(afterDay1, day))

        // Streak up to Day 7 milestone
        var p = afterDay1
        for (offset in 1L..6L) {
            val next = RewardManager.claimDailyReward(p, day + offset)!!
            p = next.first
            if (offset == 6L) {
                assertEquals(600, next.second) // Milestone Day 7 bonus
            }
        }
        assertEquals(7, p.dailyStreak)
    }

    @Test
    fun missionAndAchievementEvaluatorsWorkCorrectly() {
        val today = 20100L
        var p = MissionManager.ensureMissionsForToday(PlayerProgress(), today)
        p = MissionManager.recordRunProgress(
            progress = p,
            coinsCollected = 20,
            levelCompleted = true,
            backflips = 2,
            perfectLandings = 1,
            crashFreeFinish = true,
            today = today,
        ).copy(
            totalLevelsCompleted = 1,
            totalBackflips = 2,
            levelRecords = mapOf(1 to LevelRecord(1, completed = true, stars = 3, bestTimeSec = 11f, bestScore = 1500)),
        )

        val unlocked = AchievementManager.evaluateUnlocks(p)
        assertTrue("first_ride" in unlocked)
        assertTrue("first_backflip" in unlocked)
    }
}
