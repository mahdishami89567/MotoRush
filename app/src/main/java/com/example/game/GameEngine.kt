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
    var controlSize:Float=1f

    @Volatile var throttleHeld: Boolean = false
    @Volatile var brakeHeld: Boolean = false
    @Volatile var touchThrottleHeld: Boolean = false
    @Volatile var touchBrakeHeld: Boolean = false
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

    var ride = Ride.STORY
    var onlineX = -100f
    var onlineFinished = false
    val distance get() = bike.x
    private var charge = 100f
    private var nitroTime = 0f
    private var checkpointX = 0f
    private var covered = 0f
    private var lastPaidDistance = 0f
    private var grace = 0f
    private var wheelie = 0f
    private val rivals = List(3) { Motorcycle() }
    private val ghost = Motorcycle()
    private var policeX = -15f
    private var pursuitSpeed = 0f
    private var rank = 1
    private val botSpeed = FloatArray(3)
    private var slowTime = 0f
    private var slowedJump = false
    private var recoveryUsed = false
    private var paidScore = 0
    private var paidCoins = 0

    fun duelResult(message:String) {
        if (ride==Ride.DUEL) _hudState.value=_hudState.value.copy(status=message)
    }

    fun boost() {
        if (phase != PlayPhase.PLAYING || charge < 50 || nitroTime > 0f) return
        charge -= 50f
        nitroTime = 1.1f
        soundManager.playBoost()
    }

    private fun moveGhost(rider: Motorcycle, x: Float) {
        val floor = terrain.sampleTerrainOnly(x)
        rider.x = x
        rider.y = floor.y + rider.spec.wheelRadiusM + 0.04f
        rider.angleRad = floor.slopeAngleRad
        rider.updateWheelWorldPositions()
        rider.rearWheel.spinAngleRad = x / rider.spec.wheelRadiusM
        rider.frontWheel.spinAngleRad = rider.rearWheel.spinAngleRad
    }

    private fun rideStep(dt: Float) {
        grace = (grace - dt).coerceAtLeast(0f)
        if (nitroTime > 0f) {
            nitroTime -= dt
            bike.vx = minOf(bike.vx + 32f*dt, bike.stats.maxSpeedMps * 1.45f)
        } else charge = minOf(100f, charge + dt * 4f)
        if (ride != Ride.DUEL && bike.x > checkpointX + 42f && bike.rearWheel.isGrounded &&
            abs(terrain.sampleTerrainOnly(bike.x).slopeAngleRad) < 0.14f &&
            level.gaps.none { bike.x in (it.startX-10f)..(it.endX+2f) } &&
            activeObstacles.none { abs(it.currentX-bike.x) < 6f }) {
            checkpointX = bike.x
            recoveryUsed = false
            popups.spawn("ذخیره شد", "", 0xFF58FFCA.toInt(), bike.x,bike.y+1.4f,0.65f)
        }
        if (!bike.isAirborne) slowedJump = false
        if (!slowedJump && bike.isAirborne && bike.airTimeSec > 0.5f && abs(bike.vy)<2f && ride != Ride.DUEL) {
            slowTime = 0.35f
            slowedJump = true
        }
        if (bike.rearWheel.isGrounded && bike.angleRad > 0.32f && tiltBackHeld && bike.vx > 4f) {
            wheelie += dt
            if (wheelie >= 0.7f) {
                charge = minOf(100f, charge + 15f)
                popups.spawn("تک‌چرخ", "+۱۵ نیترو", 0xFFFFCE65.toInt(),bike.x,bike.y+1.6f,0.65f)
                wheelie = 0f
            }
        } else wheelie = 0f
        if (ride == Ride.RACE) {
            rank = 1
            for (i in rivals.indices) {
                val r = rivals[i]
                val slope = terrain.sampleTerrainOnly(r.x + 4f).slopeAngleRad
                val target = 16f + i*2.3f - abs(slope)*6f + (bike.x-r.x).coerceIn(-12f,12f)*0.15f
                botSpeed[i] += (target-botSpeed[i])*dt*1.5f
                moveGhost(r, minOf(level.finishX+2f, r.x+botSpeed[i]*dt))
                if (r.x > bike.x) rank++
            }
        }
        if (ride == Ride.CHASE) {
            pursuitSpeed += ((16f + minOf(8f,elapsedTimeSec*0.35f))-pursuitSpeed)*dt
            policeX = maxOf(bike.x-24f,policeX + pursuitSpeed*dt)
            moveGhost(ghost,policeX)
            if (policeX >= bike.x-1f && grace <= 0f) triggerCrash("پلیس بهت رسید")
        }
        if (ride == Ride.DUEL) moveGhost(ghost,onlineX)
    }

    fun recover() {
        if (phase != PlayPhase.CRASHED || checkpointX <= 0f || recoveryUsed || !crashReported) return
        recoveryUsed = true
        val stats = bike.stats
        bike.reset(checkpointX,terrain.sampleTerrainOnly(checkpointX).y,bike.spec,BikeUpgrades(),bike.customization)
        bike.stats = stats
        bike.vx = 8f
        camera.reset(checkpointX,bike.y,lastViewportW,lastViewportH)
        policeX = checkpointX-14f
        grace = 1.5f
        clearControls()
        phase = PlayPhase.PLAYING
        soundManager.startEngineLoop()
        emitHudSnapshot(crashReason = "")
    }

    private fun continueRoad() {
        covered += level.finishX
        level = com.example.levels.LevelDefinitions.road(31 + ((level.levelNumber-31+5)%100))
        terrain = TerrainPhysics(level)
        physics = MotorcyclePhysics(terrain)
        activeCoins = level.coins.map { it.copy(collected=false) }
        activeObstacles = level.obstacles.map { it.copy() }
        bike.x = 0f
        bike.y = bike.spec.wheelRadiusM + 0.1f
        bike.vy = 0f
        bike.angleRad = 0f
        bike.angularVel = 0f
        bike.updateWheelWorldPositions()
        camera.reset(0f,0f,lastViewportW,lastViewportH)
        checkpointX = 0f
        maxDistanceX = 0f
        recoveryUsed = false
    }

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

        level = if(ride==Ride.PRACTICE) com.example.levels.TrackBuilder(1,"پیست تمرین","بدون جایزه و محدودیت خرید",com.example.levels.LevelEnvironment.GREEN_HILLS,1)
            .flat(30f).bump(18f,1.2f,coinsArc=false).flat(15f).ramp(15f,1.4f).hill(18f,-1.4f).flat(110f).build(60f,0)
            else LevelManager.getLevel(levelNumber)
        terrain = TerrainPhysics(level)
        physics = MotorcyclePhysics(terrain)
        activeCoins = level.coins.map { it.copy(collected = false) }
        activeObstacles = level.obstacles.map { it.copy() }

        val startGround = terrain.sampleTerrainOnly(0f)
        bike.reset(0f, startGround.y, bikeSpec, upgrades, customization)
        camera.reset(0f, startGround.y, lastViewportW, lastViewportH)

        charge = 100f
        nitroTime = 0f
        checkpointX = 0f
        paidScore = 0
        paidCoins = 0
        lastPaidDistance = 0f
        recoveryUsed = false
        grace = 0f
        wheelie = 0f
        slowTime = 0f
        slowedJump = false
        rank = 1
        covered = 0f
        policeX = -15f
        pursuitSpeed = 0f
        onlineX = -100f
        onlineFinished = false
        for (i in rivals.indices) {
            botSpeed[i] = 0f
            rivals[i].reset(-1f-i,0f,com.example.entities.MotorcycleCatalog.bikes[i+1],BikeUpgrades())
        }
        ghost.reset(-15f,0f,com.example.entities.MotorcycleCatalog.bikes[6],BikeUpgrades(),BikeCustomization(bodyColor=0xFFFFFFFF.toInt()))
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
        clearControls()
        dragTiltInput = 0f

        tutorialActive = showInteractiveTutorial
        tutorialStep = if (tutorialActive) TutorialStep.ACCELERATE else TutorialStep.COMPLETED
        tutorialStepTimer = 0f

        soundManager.setEngineProfile(bikeSpec.soundProfile)
        soundManager.startEngineLoop()
        emitHudSnapshot("", 0, 0)
    }

    fun clearControls() {
        throttleHeld=false; brakeHeld=false; touchThrottleHeld=false; touchBrakeHeld=false
        tiltBackHeld=false; tiltFrontHeld=false; dragTiltInput=0f
    }

    fun pause() {
        clearControls()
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
            if(width!=lastViewportW || height!=lastViewportH) {
                clearControls()
                camera.reset(bike.x,bike.y,width,height)
            }
            lastViewportW = width
            lastViewportH = height
        }
    }

    fun stepFrame(dt: Float) {
        val raw = dt.coerceIn(0.001f, 0.04f)
        val clampedDt = if (slowTime > 0f) raw*0.45f else raw
        if (phase == PlayPhase.PAUSED) {
            soundManager.updateEngineRpm(0f, 0f, isPausedOrEnded = true)
            return
        }

        slowTime -= raw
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

        val throttle = if ((throttleHeld || touchThrottleHeld) && phase == PlayPhase.PLAYING) 1f else 0f
        val brake = if ((brakeHeld || touchBrakeHeld) && phase == PlayPhase.PLAYING) 1f else 0f
        val buttonTilt = (if (tiltBackHeld) 1f else 0f) - (if (tiltFrontHeld) 1f else 0f)
        val airTilt = (buttonTilt + dragTiltInput).coerceIn(-1.2f, 1.2f)

        if (phase == PlayPhase.PLAYING) rideStep(clampedDt)
        val physResult = physics.step(
            bike = bike,
            obstacles = activeObstacles,
            throttleInput = throttle*(1f-0.12f*RoadConditions.rain(level.levelNumber,elapsedTimeSec)),
            brakeInput = brake*(1f-0.25f*RoadConditions.rain(level.levelNumber,elapsedTimeSec)),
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
                val txt = if (physResult.airborneFlipJustCompleted > 0) "چرخش عقب!" else "چرخش جلو!"
                popups.spawn(txt, "درست فرود بیا!", 0xFF00E5FF.toInt(), bike.x, bike.y + 1.8f, 0.9f)
            }

            if (physResult.crashedByBadLanding) {
                triggerCrash("زاویهٔ فرود نامناسب")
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
                            subText = "${banner.points} امتیاز و ${banner.bonusCoins} سکه",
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
                popups.spawn("شتاب توربو!", "سرعت بیشتر", 0xFF00E5FF.toInt(), bike.x, bike.y + 1.6f, 1.0f)
            }

            if (events.hitBouncePad) {
                bounceCooldownSec = 0.65f
                bike.vy = maxOf(bike.vy + 14.5f, 14.0f)
                bike.vx = maxOf(bike.vx, 12.5f)
                soundManager.playJump()
                popups.spawn("پرش عظیم!", "بچرخ!", 0xFFFF6B1A.toInt(), bike.x, bike.y + 1.6f, 1.1f)
            }

            val trafficHit=RoadConditions.cars(level,elapsedTimeSec,bike.x).firstOrNull {
                RoadConditions.hits(it,bike.x,bike.y,terrain.sampleTerrainOnly(it.x).y)
            }
            if(trafficHit!=null && phase==PlayPhase.PLAYING && grace<=0f) {
                if(kotlin.math.abs(bike.vx-trafficHit.speed)>5f) triggerCrash("برخورد با خودرو")
                else {bike.vx=minOf(bike.vx,trafficHit.speed);grace=0.8f;camera.triggerShake(0.2f)}
            }
            if (events.crashed) {
                triggerCrash(events.crashReason)
            } else if (events.reachedFinish && !victoryReported) {
                if (phase == PlayPhase.PLAYING) { if (ride == Ride.FREE || ride == Ride.ENDLESS) continueRoad() else triggerVictory() }
            }
        } else if (phase == PlayPhase.CRASHED) {
            crashDelayTimer += clampedDt
            if (crashDelayTimer >= 0.85f && !crashReported) {
                crashReported = true
                soundManager.playFail()
                onGameOver(
                    LevelFailResult(
                        levelNumber = level.levelNumber,
                        score = (scoreManager.score-paidScore).coerceAtLeast(0),
                        coinsCollected = coinsEarnedInRun-paidCoins,
                        distanceMeters = covered + maxDistanceX-lastPaidDistance,
                        crashReason = _hudState.value.crashReason,
                    )
                )
                paidCoins = coinsEarnedInRun
                paidScore = scoreManager.score
                lastPaidDistance = covered + maxDistanceX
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
        if (ride == Ride.FREE) {
            val keep = bike.stats
            bike.reset(checkpointX,terrain.sampleTerrainOnly(checkpointX).y,bike.spec,BikeUpgrades(),bike.customization)
            camera.reset(checkpointX,bike.y,lastViewportW,lastViewportH)
            bike.stats = keep
            bike.vx = 7f
            return
        }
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
        popups.spawn("تصادف!", reason.uppercase(), 0xFFEF4444.toInt(), bike.x, bike.y + 1.5f, 1.3f)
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
        val starBonus = stars * 15 + (if (ride == Ride.RACE) (4-rank)*25 else 0)
        val totalCoins = if(ride==Ride.PRACTICE) 0 else level.baseRewardCoins + coinsEarnedInRun + scoreManager.stuntBonusCoins + starBonus
        val finalScore = scoreManager.score + (stars * 250)

        emitHudSnapshot(earnedStars = stars, totalEarnedCoins = totalCoins, overrideScore = finalScore)

        onLevelCompleted(
            LevelFinishResult(
                levelNumber = level.levelNumber,
                completionTimeSec = elapsedTimeSec,
                score = finalScore,
                coinsCollected = coinsEarnedInRun - paidCoins,
                totalCoinsInLevel = activeCoins.size,
                stuntBonusCoins = scoreManager.stuntBonusCoins,
                baseLevelCoins = level.baseRewardCoins + starBonus,
                stars = stars,
                stuntsCount = scoreManager.stuntCount,
                backflips = scoreManager.backflipCount,
                frontflips = scoreManager.frontflipCount,
                perfectLandings = scoreManager.perfectLandingCount,
                distanceMeters = level.finishX.coerceAtLeast(maxDistanceX) - lastPaidDistance,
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
            ride = ride,
            nitro = charge.toInt(),
            checkpoint = checkpointX > 0 && !recoveryUsed && crashReported && phase == PlayPhase.CRASHED,
            status = when (ride) {
                Ride.RACE -> "رتبهٔ $rank از ۴"
                Ride.CHASE -> "پلیس • ${(bike.x-policeX).toInt().coerceAtLeast(0)} متر"
                Ride.PRACTICE -> "تمرین آزاد • بدون جایزه"
                Ride.ENDLESS, Ride.FREE -> "${(covered+bike.x).toInt()} متر"
                Ride.DUEL -> if (onlineX == -200f) "ارتباط قطع شد" else if (onlineFinished) "حریف رسید" else if (onlineX < -50) "اتصال…" else if (bike.x >= onlineX) "پیشتازی" else "حریف جلوتر است"
                else -> if(RoadConditions.rain(level.levelNumber,elapsedTimeSec)>0.4f) "جاده خیس • ترمز زودتر" else ""
            },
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
            score = overrideScore ?: if (victoryReported) _hudState.value.score else scoreManager.score,
            comboMultiplier = scoreManager.comboMultiplier,
            stuntCount = scoreManager.stuntCount,
            backflips = scoreManager.backflipCount,
            frontflips = scoreManager.frontflipCount,
            perfectLandings = scoreManager.perfectLandingCount,
            earnedStars = earnedStars,
            totalEarnedCoins = totalEarnedCoins,
            crashReason = crashReason,
            isAirborne = bike.isAirborne,
            controlSize=controlSize,
            activeThrottle = throttleHeld || touchThrottleHeld,
            activeBrake = brakeHeld || touchBrakeHeld,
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
            terrain = terrain, ride = ride, rivals = rivals, ghost = ghost,
            boosting = nitroTime > 0f,
        )
    }
}
