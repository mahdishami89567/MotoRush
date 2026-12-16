package com.example.game

import android.graphics.Canvas
import android.graphics.Color
import com.example.audio.SoundManager
import com.example.entities.BikeCustomization
import com.example.entities.BikeUpgrades
import com.example.entities.Coin
import com.example.entities.CustomizationCatalog
import com.example.entities.Motorcycle
import com.example.entities.MotorcycleSpec
import com.example.entities.Obstacle
import com.example.entities.ParticleKind
import com.example.entities.ParticlePool
import com.example.entities.PopupPool
import com.example.entities.TireTrailStyle
import com.example.levels.LevelDefinition
import com.example.levels.LevelManager
import com.example.physics.CollisionDetector
import com.example.physics.MotorcyclePhysics
import com.example.physics.TerrainPhysics
import com.example.systems.ScoreManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val soundManager: SoundManager,
    private val onLevelCompleted: (LevelFinishResult) -> Unit,
    private val onGameOver: (LevelFailResult) -> Unit,
    private val onTutorialCompleted: () -> Unit = {},
) {
    data class LevelFinishResult(
        val levelNumber: Int,
        val completionTimeSec: Float,
        val score: Int,
        val coinsCollected: Int,
        val totalCoinsInLevel: Int,
        val stuntBonusCoins: Int,
        val baseLevelCoins: Int,
        val stars: Int,
        val stuntsCount: Int,
        val backflips: Int,
        val frontflips: Int,
        val perfectLandings: Int,
        val distanceMeters: Float,
        val crashFree: Boolean,
    )

    data class LevelFailResult(
        val levelNumber: Int,
        val score: Int,
        val coinsCollected: Int,
        val distanceMeters: Float,
        val crashReason: String,
    )

    private var level: LevelDefinition = LevelManager.getLevel(1)
    private var terrain = TerrainPhysics(level)
    private var physics = MotorcyclePhysics(terrain)
    private val collisions = CollisionDetector()
    private val scoreManager = ScoreManager()
    private val camera = GameCamera()
    private val renderer = GameRenderer()
    private val particles = ParticlePool(240)
    private val popups = PopupPool(12)

    val bike = Motorcycle()
    private var activeCoins: List<Coin> = emptyList()
    private var activeObstacles: List<Obstacle> = emptyList()

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    var graphicsQuality: Int = 2
    var controlSensitivity: Float = 1.0f

    @Volatile var throttleHeld: Boolean = false
    @Volatile var brakeHeld: Boolean = false
    @Volatile var tiltBackHeld: Boolean = false
    @Volatile var tiltFrontHeld: Boolean = false
    @Volatile var dragTiltInput: Float = 0f

    private var phase: PlayPhase = PlayPhase.PLAYING
    private var elapsedTimeSec: Float = 0f
    private var coinsCollectedCount: Int = 0
    private var coinsEarnedInRun: Int = 0
    private var maxDistanceX: Float = 0f
    private var crashesThisAttempt: Int = 0
    private var boostCooldownSec: Float = 0f
    private var bounceCooldownSec: Float = 0f
    private var crashDelayTimer: Float = 0f
    private var crashReported: Boolean = false
    private var victoryReported: Boolean = false
    private var dustEmitTimer: Float = 0f
    private var lastViewportW: Int = 1080
    private var lastViewportH: Int = 720
    private var wasAirbornePrev: Boolean = false

    private var tutorialActive: Boolean = false
    private var tutorialStep: TutorialStep = TutorialStep.COMPLETED
    private var tutorialStepTimer: Float = 0f

    fun loadLevel(
        levelNumber: Int,
        bikeSpec: MotorcycleSpec,
        upgrades: BikeUpgrades,
        customization: BikeCustomization,
        showInteractiveTutorial: Boolean = false,
        viewportW: Int = lastViewportW,
        viewportH: Int = lastViewportH,
    ) {
        lastViewportW = viewportW.coerceAtLeast(320)
        lastViewportH = viewportH.coerceAtLeast(320)

        level = LevelManager.getLevel(levelNumber)
        terrain = TerrainPhysics(level)
        physics = MotorcyclePhysics(terrain)
        activeCoins = level.coins.map { it.copy(collected = false) }
        activeObstacles = level.obstacles.map { it.copy() }

        val startGround = terrain.sampleTerrainOnly(0f)
        bike.reset(0f, startGround.y, bikeSpec, upgrades, customization)
        camera.reset(0f, startGround.y, lastViewportW, lastViewportH)

        scoreManager.reset()
        particles.clear()
        popups.clear()

        phase = PlayPhase.PLAYING
        elapsedTimeSec = 0f
        coinsCollectedCount = 0
        coinsEarnedInRun = 0
        maxDistanceX = 0f
        crashesThisAttempt = 0
        boostCooldownSec = 0f
        bounceCooldownSec = 0f
        crashDelayTimer = 0f
        crashReported = false
        victoryReported = false
        wasAirbornePrev = false
        throttleHeld = false
        brakeHeld = false
        tiltBackHeld = false
        tiltFrontHeld = false
        dragTiltInput = 0f

        tutorialActive = showInteractiveTutorial || level.isTutorial
        tutorialStep = if (tutorialActive) TutorialStep.ACCELERATE else TutorialStep.COMPLETED
        tutorialStepTimer = 0f

        soundManager.setEngineProfile(bikeSpec.soundProfile)
        soundManager.startEngineLoop()
        emitHudSnapshot()
    }

    fun pause() {
        if (phase == PlayPhase.PLAYING) {
            phase = PlayPhase.PAUSED
            soundManager.pauseEngineLoop()
            emitHudSnapshot()
        }
    }

    fun resume() {
        if (phase == PlayPhase.PAUSED) {
            phase = PlayPhase.PLAYING
            soundManager.startEngineLoop()
            emitHudSnapshot()
        }
    }

    fun updateViewport(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            lastViewportW = width
            lastViewportH = height
        }
    }

    fun stepFrame(dt: Float) {
        val clampedDt = dt.coerceIn(0.001f, 0.04f)
        if (phase == PlayPhase.PAUSED) {
            soundManager.updateEngineRpm(0f, 0f, isPausedOrEnded = true)
            return
        }

        particles.update(clampedDt)
        popups.update(clampedDt)

        if (phase == PlayPhase.VICTORY) {
            camera.update(bike, lastViewportW, lastViewportH, clampedDt)
            soundManager.updateEngineRpm(0f, 0f, isPausedOrEnded = true)
            return
        }

        for (obs in activeObstacles) {
            obs.update(elapsedTimeSec)
        }

        if (boostCooldownSec > 0f) boostCooldownSec -= clampedDt
        if (bounceCooldownSec > 0f) bounceCooldownSec -= clampedDt

        val throttle = if (throttleHeld && phase == PlayPhase.PLAYING) 1f else 0f
        val brake = if (brakeHeld && phase == PlayPhase.PLAYING) 1f else 0f
        val buttonTilt = (if (tiltBackHeld) 1f else 0f) - (if (tiltFrontHeld) 1f else 0f)
        val airTilt = (buttonTilt + dragTiltInput).coerceIn(-1.2f, 1.2f)

        val physResult = physics.step(
            bike = bike,
            obstacles = activeObstacles,
            throttleInput = throttle,
            brakeInput = brake,
            airTiltInput = airTilt,
            controlSensitivity = controlSensitivity,
            dt = clampedDt,
        )

        if (phase == PlayPhase.PLAYING) {
            elapsedTimeSec += clampedDt
            scoreManager.update(clampedDt)
            advanceTutorial(clampedDt, throttle, brake, airTilt)

            if (bike.x > maxDistanceX) {
                scoreManager.addDistanceScore(bike.x - maxDistanceX)
                maxDistanceX = bike.x
            }

            if (bike.isAirborne && !wasAirbornePrev && bike.vy > 3.5f) {
                soundManager.playJump()
            }
            wasAirbornePrev = bike.isAirborne

            if (physResult.airborneFlipJustCompleted != 0) {
                val txt = if (physResult.airborneFlipJustCompleted > 0) "BACKFLIP!" else "FRONTFLIP!"
                popups.spawn(txt, "LAND CLEAN!", 0xFF00E5FF.toInt(), bike.x, bike.y + 1.8f, 0.9f)
            }

            if (physResult.crashedByBadLanding) {
                triggerCrash("Bad landing angle")
            }

            if (physResult.landedThisFrame && !bike.isCrashed) {
                val heavy = physResult.landingImpactSpeed > 10f
                soundManager.playLand(heavy)
                if (heavy) camera.triggerShake(0.45f)

                val dustCount = if (graphicsQuality >= 1) 10 else 4
                for (i in 0 until dustCount) {
                    particles.spawn(
                        x = bike.rearWheel.worldX + (Random.nextFloat() - 0.5f) * 1.2f,
                        y = bike.rearWheel.worldY - bike.rearWheel.radius * 0.7f,
                        vx = (Random.nextFloat() - 0.5f) * 5.5f,
                        vy = Random.nextFloat() * 3.2f,
                        size = 0.14f + Random.nextFloat() * 0.12f,
                        life = 0.45f,
                        color = level.environment.dustColor,
                        kind = ParticleKind.DUST,
                    )
                }

                val banners = scoreManager.evaluateLanding(physResult)
                if (banners.isNotEmpty()) {
                    soundManager.playStunt()
                    banners.forEachIndexed { idx, banner ->
                        popups.spawn(
                            text = banner.title,
                            subText = "+${banner.points} PTS  +${banner.bonusCoins} COINS",
                            color = banner.color,
                            worldX = bike.x,
                            worldY = bike.y + 2.0f + idx * 1.15f,
                            duration = 1.65f,
                        )
                    }
                }
            }

            // Custom Tire Trail + Speed Effects
            dustEmitTimer += clampedDt
            if (dustEmitTimer >= 0.045f) {
                dustEmitTimer = 0f
                val trail = CustomizationCatalog.trailById(bike.customization.tireTrailId)
                val speedFx = CustomizationCatalog.speedEffectById(bike.customization.speedEffectId)

                if ((bike.rearWheel.isGrounded || trail != TireTrailStyle.DUST) && abs(bike.vx) > 3.5f && graphicsQuality >= 1) {
                    val trailColor = if (trail == TireTrailStyle.DUST) level.environment.dustColor else trail.colorHex
                    particles.spawn(
                        x = bike.rearWheel.worldX - 0.25f,
                        y = bike.rearWheel.worldY - bike.rearWheel.radius * 0.65f,
                        vx = -bike.vx * 0.22f + (Random.nextFloat() - 0.5f) * 1.1f,
                        vy = if (trail == TireTrailStyle.DUST) 0.7f + Random.nextFloat() else (Random.nextFloat() - 0.5f) * 0.6f,
                        size = if (trail == TireTrailStyle.DUST) 0.13f else 0.15f,
                        life = if (trail == TireTrailStyle.DUST) 0.35f else 0.45f,
                        color = trailColor,
                        kind = ParticleKind.DUST,
                    )
                }

                if (throttle > 0.35f && graphicsQuality >= 2) {
                    particles.spawn(
                        x = bike.x - cos(bike.angleRad) * 0.9f,
                        y = bike.y - sin(bike.angleRad) * 0.9f,
                        vx = -cos(bike.angleRad) * 4.5f + (Random.nextFloat() - 0.5f),
                        vy = -sin(bike.angleRad) * 4.5f + Random.nextFloat(),
                        size = 0.10f,
                        life = 0.26f,
                        color = speedFx.colorHex,
                        kind = ParticleKind.EXHAUST,
                    )
                }
            }

            val events = collisions.check(
                bike = bike,
                level = level,
                terrain = terrain,
                coins = activeCoins,
                obstacles = activeObstacles,
                boostCooldownSec = boostCooldownSec,
                bounceCooldownSec = bounceCooldownSec,
            )

            for (coin in events.collectedCoins) {
                coinsCollectedCount++
                coinsEarnedInRun += coin.value
                scoreManager.addCoinScore(coin.value)
                soundManager.playCoin()
                val burstCount = if (graphicsQuality >= 1) 7 else 3
                for (i in 0 until burstCount) {
                    val a = i * (2f * Math.PI.toFloat() / burstCount)
                    particles.spawn(
                        x = coin.x,
                        y = coin.y,
                        vx = cos(a) * 3.8f,
                        vy = sin(a) * 3.8f,
                        size = 0.11f,
                        life = 0.38f,
                        color = 0xFFFFD13B.toInt(),
                        kind = ParticleKind.COIN_BURST,
                    )
                }
            }

            if (events.hitBoostPad) {
                boostCooldownSec = 0.75f
                bike.vx = maxOf(bike.vx + 9.5f, bike.stats.maxSpeedMps * 1.18f)
                soundManager.playBoost()
                camera.triggerShake(0.35f)
                popups.spawn("TURBO BOOST!", "+SPEED", 0xFF00E5FF.toInt(), bike.x, bike.y + 1.6f, 1.0f)
            }

            if (events.hitBouncePad) {
                bounceCooldownSec = 0.65f
                bike.vy = maxOf(bike.vy + 14.5f, 14.0f)
                bike.vx = maxOf(bike.vx, 12.5f)
                soundManager.playJump()
                popups.spawn("MEGA BOUNCE!", "DO A FLIP!", 0xFFFF6B1A.toInt(), bike.x, bike.y + 1.6f, 1.1f)
            }

            if (events.crashed) {
                triggerCrash(events.crashReason)
            } else if (events.reachedFinish && !victoryReported) {
                triggerVictory()
            }
        } else if (phase == PlayPhase.CRASHED) {
            crashDelayTimer += clampedDt
            if (crashDelayTimer >= 0.85f && !crashReported) {
                crashReported = true
                soundManager.playFail()
                onGameOver(
                    LevelFailResult(
                        levelNumber = level.levelNumber,
                        score = scoreManager.score,
                        coinsCollected = coinsEarnedInRun,
                        distanceMeters = maxDistanceX.coerceAtLeast(0f),
                        crashReason = _hudState.value.crashReason,
                    )
                )
            }
        }

        camera.update(bike, lastViewportW, lastViewportH, clampedDt)
        soundManager.updateEngineRpm(bike.vx, throttle, isPausedOrEnded = phase != PlayPhase.PLAYING)
        emitHudSnapshot()
    }

    private fun advanceTutorial(dt: Float, throttle: Float, brake: Float, airTilt: Float) {
        if (!tutorialActive) return
        when (tutorialStep) {
            TutorialStep.ACCELERATE -> {
                if (throttle > 0.2f && bike.x > 4f) {
                    tutorialStepTimer += dt
                    if (tutorialStepTimer >= 0.7f) {
                        tutorialStep = TutorialStep.BRAKE
                        tutorialStepTimer = 0f
                    }
                }
            }
            TutorialStep.BRAKE -> {
                tutorialStepTimer += dt
                if (brake > 0.2f || bike.x > 26f || tutorialStepTimer >= 4.0f) {
                    tutorialStep = TutorialStep.AIR_FLIPS
                    tutorialStepTimer = 0f
                }
            }
            TutorialStep.AIR_FLIPS -> {
                tutorialStepTimer += dt
                if (abs(airTilt) > 0.2f || bike.x > 65f || tutorialStepTimer >= 6.0f) {
                    tutorialStep = TutorialStep.COMPLETED
                    tutorialActive = false
                    onTutorialCompleted()
                }
            }
            TutorialStep.COMPLETED -> Unit
        }
    }

    private fun triggerCrash(reason: String) {
        if (bike.isCrashed || phase != PlayPhase.PLAYING) return
        crashesThisAttempt++
        phase = PlayPhase.CRASHED
        crashDelayTimer = 0f
        crashReported = false
        physics.triggerCrash(bike)
        camera.triggerShake(1.0f)
        soundManager.playCrash()
        soundManager.pauseEngineLoop()

        val debrisCount = if (graphicsQuality >= 1) 24 else 10
        for (i in 0 until debrisCount) {
            val angle = Random.nextFloat() * 6.28f
            val speed = 3f + Random.nextFloat() * 9f
            particles.spawn(
                x = bike.x,
                y = bike.y + 0.3f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed + 4f,
                size = 0.14f + Random.nextFloat() * 0.14f,
                life = 0.85f,
                color = if (i % 2 == 0) bike.primaryColor else 0xFFFF6B1A.toInt(),
                kind = ParticleKind.CRASH_DEBRIS,
                rotSpeed = (Random.nextFloat() - 0.5f) * 14f,
            )
        }
        popups.spawn("WIPEOUT!", reason.uppercase(), 0xFFEF4444.toInt(), bike.x, bike.y + 1.5f, 1.3f)
        emitHudSnapshot(crashReason = reason)
    }

    private fun triggerVictory() {
        victoryReported = true
        phase = PlayPhase.VICTORY
        soundManager.pauseEngineLoop()
        soundManager.playVictory()

        val confettiColors = intArrayOf(
            0xFFFFD13B.toInt(),
            0xFF00E5FF.toInt(),
            0xFFFF6B1A.toInt(),
            0xFF22C55E.toInt(),
            0xFFEC4899.toInt(),
        )
        val confettiCount = if (graphicsQuality >= 1) 42 else 16
        for (i in 0 until confettiCount) {
            particles.spawn(
                x = bike.x + (Random.nextFloat() - 0.5f) * 4f,
                y = bike.y + 2.5f + Random.nextFloat() * 2f,
                vx = (Random.nextFloat() - 0.5f) * 12f,
                vy = 4f + Random.nextFloat() * 10f,
                size = 0.16f,
                life = 1.6f,
                color = confettiColors[i % confettiColors.size],
                kind = ParticleKind.CONFETTI,
                rotSpeed = (Random.nextFloat() - 0.5f) * 12f,
            )
        }

        val stars = LevelManager.calculateStars(
            level = level,
            completionTimeSec = elapsedTimeSec,
            coinsCollected = coinsCollectedCount,
            totalCoins = activeCoins.size,
            stuntsCount = scoreManager.stuntCount,
            crashedCount = crashesThisAttempt,
        )
        val starBonus = stars * 15
        val totalCoins = level.baseRewardCoins + coinsEarnedInRun + scoreManager.stuntBonusCoins + starBonus
        val finalScore = scoreManager.score + (stars * 250)

        emitHudSnapshot(earnedStars = stars, totalEarnedCoins = totalCoins, overrideScore = finalScore)

        onLevelCompleted(
            LevelFinishResult(
                levelNumber = level.levelNumber,
                completionTimeSec = elapsedTimeSec,
                score = finalScore,
                coinsCollected = coinsEarnedInRun,
                totalCoinsInLevel = activeCoins.size,
                stuntBonusCoins = scoreManager.stuntBonusCoins,
                baseLevelCoins = level.baseRewardCoins + starBonus,
                stars = stars,
                stuntsCount = scoreManager.stuntCount,
                backflips = scoreManager.backflipCount,
                frontflips = scoreManager.frontflipCount,
                perfectLandings = scoreManager.perfectLandingCount,
                distanceMeters = level.finishX.coerceAtLeast(maxDistanceX),
                crashFree = crashesThisAttempt == 0,
            )
        )
    }

    private fun emitHudSnapshot(
        crashReason: String = _hudState.value.crashReason,
        earnedStars: Int = _hudState.value.earnedStars,
        totalEarnedCoins: Int = _hudState.value.totalEarnedCoins,
        overrideScore: Int? = null,
    ) {
        val progress = (bike.x / level.finishX.coerceAtLeast(1f)).coerceIn(0f, 1f)
        _hudState.value = GameHudState(
            levelNumber = level.levelNumber,
            levelTitle = level.title,
            environmentName = level.environment.displayName,
            isTutorial = tutorialActive,
            tutorialStep = tutorialStep,
            phase = phase,
            elapsedTimeSec = elapsedTimeSec,
            targetTimeSec = level.targetTimeSec,
            progressFraction = progress,
            speedKmh = (abs(bike.vx) * 3.6f).toInt(),
            coinsCollected = coinsCollectedCount,
            totalCoinsInLevel = activeCoins.size,
            score = overrideScore ?: scoreManager.score,
            comboMultiplier = scoreManager.comboMultiplier,
            stuntCount = scoreManager.stuntCount,
            backflips = scoreManager.backflipCount,
            frontflips = scoreManager.frontflipCount,
            perfectLandings = scoreManager.perfectLandingCount,
            earnedStars = earnedStars,
            totalEarnedCoins = totalEarnedCoins,
            crashReason = crashReason,
            isAirborne = bike.isAirborne,
            activeThrottle = throttleHeld,
            activeBrake = brakeHeld,
            activeTiltBack = tiltBackHeld,
            activeTiltFront = tiltFrontHeld,
        )
    }

    fun draw(canvas: Canvas, width: Int, height: Int) {
        updateViewport(width, height)
        renderer.render(
            canvas = canvas,
            width = width,
            height = height,
            level = level,
            bike = bike,
            camera = camera,
            coins = activeCoins,
            obstacles = activeObstacles,
            particles = particles,
            popups = popups,
            elapsedTimeSec = elapsedTimeSec,
            graphicsQuality = graphicsQuality,
        )
    }
}
