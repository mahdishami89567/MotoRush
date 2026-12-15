package com.example.entities

import kotlin.math.cos
import kotlin.math.sin

class Motorcycle {
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f

    // Chassis orientation in radians (0 = facing right, + = front wheel tilted up / backflip)
    var angleRad: Float = 0f
    var angularVel: Float = 0f

    var spec: MotorcycleSpec = MotorcycleCatalog.bikes.first()
    var primaryColor: Int = spec.defaultPrimaryColor
    var accentColor: Int = spec.defaultAccentColor
    var stats: EffectiveBikeStats = spec.computeEffectiveStats(BikeUpgrades())

    val rearWheel = Wheel()
    val frontWheel = Wheel()

    var riderLean: Float = 0f
    var throttleAmount: Float = 0f
    var brakeAmount: Float = 0f
    var isCrashed: Boolean = false
    var crashTimer: Float = 0f
    var crashSpin: Float = 0f

    // Airborne tracking for stunts
    var isAirborne: Boolean = false
    var airTimeSec: Float = 0f
    var airStartX: Float = 0f
    var airStartAngleRad: Float = 0f
    var cumulativeAirRotationRad: Float = 0f
    var flipsPerformedInJump: Int = 0
    var maxHeightInJump: Float = 0f

    fun reset(
        startX: Float,
        startY: Float,
        bikeSpec: MotorcycleSpec,
        upgrades: BikeUpgrades,
        customPrimaryColor: Int?,
    ) {
        spec = bikeSpec
        stats = bikeSpec.computeEffectiveStats(upgrades)
        primaryColor = customPrimaryColor ?: bikeSpec.defaultPrimaryColor
        accentColor = bikeSpec.defaultAccentColor

        x = startX
        y = startY + bikeSpec.wheelRadiusM + 0.12f
        vx = 0f
        vy = 0f
        angleRad = 0f
        angularVel = 0f
        riderLean = 0f
        throttleAmount = 0f
        brakeAmount = 0f
        isCrashed = false
        crashTimer = 0f
        crashSpin = 0f

        isAirborne = false
        airTimeSec = 0f
        airStartX = startX
        airStartAngleRad = 0f
        cumulativeAirRotationRad = 0f
        flipsPerformedInJump = 0
        maxHeightInJump = startY

        rearWheel.radius = bikeSpec.wheelRadiusM
        frontWheel.radius = bikeSpec.wheelRadiusM
        rearWheel.spinAngleRad = 0f
        frontWheel.spinAngleRad = 0f
        rearWheel.suspensionCompression = 0f
        frontWheel.suspensionCompression = 0f
        rearWheel.suspensionVelocity = 0f
        frontWheel.suspensionVelocity = 0f
        rearWheel.isGrounded = false
        frontWheel.isGrounded = false
        updateWheelWorldPositions()
    }

    fun updateWheelWorldPositions() {
        val halfBase = spec.wheelBaseM * 0.5f
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        // Normal pointing up relative to bike chassis
        val upX = -sinA
        val upY = cosA

        // When suspension compresses, wheel moves closer to chassis along chassis up vector
        val rearSusp = rearWheel.suspensionCompression
        val frontSusp = frontWheel.suspensionCompression

        rearWheel.worldX = x - halfBase * cosA + upX * rearSusp
        rearWheel.worldY = y - halfBase * sinA + upY * rearSusp

        frontWheel.worldX = x + halfBase * cosA + upX * frontSusp
        frontWheel.worldY = y + halfBase * sinA + upY * frontSusp
    }

    fun headWorldX(): Float {
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        // Rider helmet local coordinates: slightly forward (+0.04), high (+1.06)
        return x + 0.04f * cosA - 1.06f * sinA
    }

    fun headWorldY(): Float {
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        return y + 0.04f * sinA + 1.06f * cosA
    }
}
