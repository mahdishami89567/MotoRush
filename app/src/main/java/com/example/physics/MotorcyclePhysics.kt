package com.example.physics

import com.example.entities.Motorcycle
import com.example.entities.Obstacle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class PhysicsStepResult(
    val landedThisFrame: Boolean = false,
    val landingImpactSpeed: Float = 0f,
    val isPerfectLandingAngle: Boolean = false,
    val completedAirTimeSec: Float = 0f,
    val completedJumpDistM: Float = 0f,
    val completedBackflips: Int = 0,
    val completedFrontflips: Int = 0,
    val crashedByBadLanding: Boolean = false,
    val airborneFlipJustCompleted: Int = 0, // +1 backflip, -1 frontflip
)

class MotorcyclePhysics(
    private val terrain: TerrainPhysics,
    private val suspension: SuspensionSystem = SuspensionSystem(),
) {
    companion object {
        const val GRAVITY = -22.5f
        const val TWO_PI = (2.0 * PI).toFloat()

        fun normalizeAngleRad(angle: Float): Float {
            var a = angle % TWO_PI
            if (a > PI.toFloat()) a -= TWO_PI
            if (a < -PI.toFloat()) a += TWO_PI
            return a
        }
    }

    fun step(
        bike: Motorcycle,
        obstacles: List<Obstacle>,
        throttleInput: Float, // 0..1
        brakeInput: Float, // 0..1
        airTiltInput: Float, // -1 (frontflip/CW) .. +1 (backflip/CCW)
        controlSensitivity: Float, // 0.6..1.5
        dt: Float,
    ): PhysicsStepResult {
        if (bike.isCrashed) {
            bike.crashTimer += dt
            bike.x += bike.vx * dt
            bike.y += bike.vy * dt
            bike.vy += GRAVITY * dt
            bike.angleRad += bike.crashSpin * dt
            bike.vx *= (1f - 1.8f * dt).coerceAtLeast(0f)
            val ground = terrain.sampleTerrainOnly(bike.x)
            if (bike.y < ground.y + 0.35f) {
                bike.y = ground.y + 0.35f
                bike.vy = abs(bike.vy) * 0.25f
                bike.vx *= 0.7f
                bike.crashSpin *= 0.6f
            }
            bike.updateWheelWorldPositions()
            return PhysicsStepResult()
        }

        val subSteps = 2
        val subDt = dt / subSteps

        var landedResult = false
        var maxImpact = 0f
        var perfectAngle = false
        var jumpAirTime = 0f
        var jumpDist = 0f
        var backflips = 0
        var frontflips = 0
        var badLandingCrash = false
        var liveFlipDelta = 0

        bike.throttleAmount = throttleInput.coerceIn(0f, 1f)
        bike.brakeAmount = brakeInput.coerceIn(0f, 1f)

        for (stepIdx in 0 until subSteps) {
            bike.updateWheelWorldPositions()

            val rearSurface = terrain.sampleRideableSurface(
                x = bike.rearWheel.worldX,
                wheelCenterY = bike.rearWheel.worldY,
                wheelRadius = bike.rearWheel.radius,
                obstacles = obstacles,
            )
            val frontSurface = terrain.sampleRideableSurface(
                x = bike.frontWheel.worldX,
                wheelCenterY = bike.frontWheel.worldY,
                wheelRadius = bike.frontWheel.radius,
                obstacles = obstacles,
            )

            val rearSusp = suspension.solveWheel(bike.rearWheel, rearSurface, bike, isFront = false, dt = subDt)
            val frontSusp = suspension.solveWheel(bike.frontWheel, frontSurface, bike, isFront = true, dt = subDt)

            val anyGrounded = bike.rearWheel.isGrounded || bike.frontWheel.isGrounded
            val bothGrounded = bike.rearWheel.isGrounded && bike.frontWheel.isGrounded

            // Compute average ground slope when grounded
            val avgNormalX: Float
            val avgNormalY: Float
            val targetGroundSlope: Float
            when {
                bothGrounded -> {
                    avgNormalX = (rearSurface.normalX + frontSurface.normalX) * 0.5f
                    avgNormalY = (rearSurface.normalY + frontSurface.normalY) * 0.5f
                    targetGroundSlope = (rearSurface.slopeAngleRad + frontSurface.slopeAngleRad) * 0.5f
                }
                bike.rearWheel.isGrounded -> {
                    avgNormalX = rearSurface.normalX
                    avgNormalY = rearSurface.normalY
                    targetGroundSlope = rearSurface.slopeAngleRad
                }
                bike.frontWheel.isGrounded -> {
                    avgNormalX = frontSurface.normalX
                    avgNormalY = frontSurface.normalY
                    targetGroundSlope = frontSurface.slopeAngleRad
                }
                else -> {
                    avgNormalX = 0f
                    avgNormalY = 1f
                    targetGroundSlope = 0f
                }
            }

            // Detect touchdown from airborne state
            if (anyGrounded && bike.isAirborne) {
                val angleDiff = abs(normalizeAngleRad(bike.angleRad - targetGroundSlope))
                val impact = maxOf(rearSusp.impactStrength, frontSusp.impactStrength, (-bike.vy).coerceAtLeast(0f))
                if (angleDiff > 1.98f && impact > 3.5f) {
                    badLandingCrash = true
                } else {
                    landedResult = true
                    maxImpact = impact
                    jumpAirTime = bike.airTimeSec
                    jumpDist = (bike.x - bike.airStartX).coerceAtLeast(0f)
                    perfectAngle = angleDiff < 0.34f

                    val totalRot = bike.cumulativeAirRotationRad
                    val fullThreshold = 4.95f // ~284 deg counts as full flip if landed cleanly
                    if (totalRot >= fullThreshold) {
                        backflips = ((totalRot + 1.3f) / TWO_PI).toInt().coerceAtLeast(1)
                    } else if (totalRot <= -fullThreshold) {
                        frontflips = ((-totalRot + 1.3f) / TWO_PI).toInt().coerceAtLeast(1)
                    }
                }
                bike.isAirborne = false
                bike.airTimeSec = 0f
                bike.cumulativeAirRotationRad = 0f
                bike.flipsPerformedInJump = 0
            } else if (!anyGrounded && !bike.isAirborne) {
                bike.isAirborne = true
                bike.airTimeSec = 0f
                bike.airStartX = bike.x
                bike.airStartAngleRad = bike.angleRad
                bike.cumulativeAirRotationRad = 0f
                bike.flipsPerformedInJump = 0
                bike.maxHeightInJump = bike.y
            }

            // Forces & acceleration
            var ax = 0f
            var ay = GRAVITY

            if (anyGrounded) {
                // Tangent vector pointing forward along slope
                val tanX = avgNormalY
                val tanY = -avgNormalX

                // Normal suspension support
                val totalNormal = (rearSusp.normalForceY + frontSusp.normalForceY) * 0.52f
                ax += avgNormalX * totalNormal
                ay += avgNormalY * totalNormal

                // Drive force along terrain tangent
                val currentTanSpeed = bike.vx * tanX + bike.vy * tanY
                if (bike.throttleAmount > 0.02f) {
                    val speedRatio = (currentTanSpeed / bike.stats.maxSpeedMps).coerceIn(0f, 1.15f)
                    val torqueCurve = (1.15f - speedRatio * 0.65f).coerceIn(0.25f, 1.15f)
                    val driveAcc = bike.stats.accelerationMps2 * bike.throttleAmount * torqueCurve
                    if (currentTanSpeed < bike.stats.maxSpeedMps) {
                        ax += tanX * driveAcc
                        ay += tanY * driveAcc
                    }
                }

                if (bike.brakeAmount > 0.02f) {
                    if (currentTanSpeed > 0.5f) {
                        val brakeAcc = bike.stats.brakeDecelMps2 * bike.brakeAmount
                        ax -= tanX * brakeAcc
                        ay -= tanY * brakeAcc
                    } else if (currentTanSpeed > -5.5f) {
                        // Gentle reverse when stopped
                        ax -= tanX * 9.5f * bike.brakeAmount
                        ay -= tanY * 9.5f * bike.brakeAmount
                    }
                }

                // Rolling resistance & aerodynamic drag
                ax -= bike.vx * 0.22f

                // Ground angular alignment + subtle wheelie when accelerating
                val angleErr = normalizeAngleRad(targetGroundSlope - bike.angleRad)
                val alignTorque = angleErr * (24f * bike.stats.stabilityFactor) - bike.angularVel * 7.5f
                val wheelieTorque = if (bike.throttleAmount > 0.3f && !bike.frontWheel.isGrounded && bike.rearWheel.isGrounded) {
                    2.6f * bike.throttleAmount
                } else {
                    0f
                }
                val manualGroundLean = if (airTiltInput > 0f && bike.vx > 4f && throttleInput > 0f)
                    airTiltInput * 14f else airTiltInput * 5.2f * controlSensitivity
                bike.angularVel += (alignTorque + rearSusp.pitchTorque + frontSusp.pitchTorque + wheelieTorque + manualGroundLean) * subDt
                bike.angularVel = bike.angularVel.coerceIn(-6.5f, 6.5f)

                // Position projection out of terrain if sunk deeply
                val avgPenetration = maxOf(
                    if (bike.rearWheel.isGrounded) rearSurface.y - (bike.rearWheel.worldY - bike.rearWheel.radius) else 0f,
                    if (bike.frontWheel.isGrounded) frontSurface.y - (bike.frontWheel.worldY - bike.frontWheel.radius) else 0f,
                )
                if (avgPenetration > SuspensionSystem.MAX_TRAVEL) {
                    val push = avgPenetration - SuspensionSystem.MAX_TRAVEL
                    bike.x += avgNormalX * push * 0.7f
                    bike.y += avgNormalY * push * 0.7f
                    val vn = bike.vx * avgNormalX + bike.vy * avgNormalY
                    if (vn < 0f) {
                        bike.vx -= avgNormalX * vn * 0.85f
                        bike.vy -= avgNormalY * vn * 0.85f
                    }
                }
            } else {
                // Airborne physics
                bike.airTimeSec += subDt
                if (bike.y > bike.maxHeightInJump) bike.maxHeightInJump = bike.y

                // Gentle air drag
                ax -= bike.vx * 0.08f

                // Air rotation control (frontflip / backflip)
                val sens = controlSensitivity.coerceIn(0.6f, 1.5f)
                if (abs(airTiltInput) > 0.05f) {
                    bike.angularVel += airTiltInput * bike.stats.airTorqueRadPerSec2 * sens * subDt
                } else {
                    // Subtle angular damping when no tilt pressed so bike holds angle nicely
                    bike.angularVel *= (1f - 2.2f * subDt).coerceAtLeast(0f)
                }
                val maxSpin = bike.stats.maxAirSpinSpeed * sens
                bike.angularVel = bike.angularVel.coerceIn(-maxSpin, maxSpin)

                // Track live cumulative rotation for mid-air flip counter
                val dAngle = bike.angularVel * subDt
                bike.cumulativeAirRotationRad += dAngle
                val currentFlips = (bike.cumulativeAirRotationRad / (TWO_PI * 0.88f)).toInt()
                if (currentFlips != bike.flipsPerformedInJump) {
                    liveFlipDelta = if (currentFlips > bike.flipsPerformedInJump) 1 else -1
                    bike.flipsPerformedInJump = currentFlips
                }
            }

            // Integrate linear & angular velocity
            bike.vx += ax * subDt
            bike.vy += ay * subDt
            bike.vx = bike.vx.coerceIn(-12f, bike.stats.maxSpeedMps * 1.35f)
            bike.vy = bike.vy.coerceIn(-36f, 28f)

            bike.x += bike.vx * subDt
            bike.y += bike.vy * subDt
            bike.angleRad += bike.angularVel * subDt

            // Prevent reversing behind start pad
            if (bike.x < -5f) {
                bike.x = -5f
                if (bike.vx < 0f) bike.vx = 0f
            }

            // Spin wheels visually based on ground speed or throttle
            val wheelTargetSpin = if (anyGrounded) {
                -(bike.vx / bike.rearWheel.radius)
            } else {
                -(bike.vx / bike.rearWheel.radius) - bike.throttleAmount * 14f
            }
            bike.rearWheel.angularVelocity = wheelTargetSpin
            bike.frontWheel.angularVelocity = if (bike.frontWheel.isGrounded) wheelTargetSpin else bike.frontWheel.angularVelocity * 0.98f
            bike.rearWheel.spinAngleRad += bike.rearWheel.angularVelocity * subDt
            bike.frontWheel.spinAngleRad += bike.frontWheel.angularVelocity * subDt

            // Smooth rider lean animation
            val targetLean = when {
                abs(airTiltInput) > 0.1f -> airTiltInput * 0.38f
                bike.throttleAmount > 0.2f -> -0.22f
                bike.brakeAmount > 0.2f -> 0.25f
                else -> 0f
            }
            bike.riderLean += (targetLean - bike.riderLean) * (8f * subDt).coerceAtMost(1f)
        }

        bike.updateWheelWorldPositions()

        return PhysicsStepResult(
            landedThisFrame = landedResult,
            landingImpactSpeed = maxImpact,
            isPerfectLandingAngle = perfectAngle,
            completedAirTimeSec = jumpAirTime,
            completedJumpDistM = jumpDist,
            completedBackflips = backflips,
            completedFrontflips = frontflips,
            crashedByBadLanding = badLandingCrash,
            airborneFlipJustCompleted = liveFlipDelta,
        )
    }

    fun triggerCrash(bike: Motorcycle) {
        if (bike.isCrashed) return
        bike.isCrashed = true
        bike.crashTimer = 0f
        bike.vy = maxOf(bike.vy, 4.5f)
        bike.vx *= 0.45f
        bike.crashSpin = if (bike.angularVel >= 0f) 7.5f else -7.5f
    }

}
