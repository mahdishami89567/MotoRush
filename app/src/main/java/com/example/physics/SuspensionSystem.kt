package com.example.physics

import com.example.entities.Motorcycle
import com.example.entities.Wheel

class SuspensionSystem {
    companion object {
        const val MAX_TRAVEL = 0.24f
        const val SPRING_STIFFNESS = 115f
        const val BASE_DAMPING = 16f
    }

    data class SuspensionOutput(
        val normalForceY: Float,
        val pitchTorque: Float,
        val impactStrength: Float,
    )

    fun solveWheel(
        wheel: Wheel,
        surface: SurfaceHit,
        bike: Motorcycle,
        isFront: Boolean,
        dt: Float,
    ): SuspensionOutput {
        val wheelBottom = wheel.worldY - wheel.radius
        val penetration = surface.y - wheelBottom

        if (penetration > 0f) {
            val prevGrounded = wheel.isGrounded
            wheel.isGrounded = true
            wheel.groundNormalX = surface.normalX
            wheel.groundNormalY = surface.normalY

            val targetComp = penetration.coerceIn(0f, MAX_TRAVEL)
            val compDelta = targetComp - wheel.suspensionCompression
            wheel.suspensionVelocity = compDelta / dt.coerceAtLeast(0.001f)
            wheel.suspensionCompression = targetComp

            val damping = BASE_DAMPING * bike.stats.suspensionDamping
            val springForce = SPRING_STIFFNESS * targetComp + (damping * 0.25f) * wheel.suspensionVelocity.coerceAtLeast(0f)

            // Extra hard penetration correction if bottomed out beyond max travel
            val hardPush = if (penetration > MAX_TRAVEL) (penetration - MAX_TRAVEL) * 420f else 0f
            val totalUpForce = (springForce + hardPush).coerceIn(0f, 160f)

            val leverSign = if (isFront) 1f else -1f
            val pitchTorque = leverSign * totalUpForce * 0.19f
            val impact = if (!prevGrounded) (-bike.vy).coerceAtLeast(0f) else 0f

            return SuspensionOutput(
                normalForceY = totalUpForce,
                pitchTorque = pitchTorque,
                impactStrength = impact,
            )
        } else {
            wheel.isGrounded = false
            // Relax suspension smoothly back to 0
            val relaxRate = 9f * dt
            wheel.suspensionCompression = (wheel.suspensionCompression - relaxRate).coerceAtLeast(0f)
            wheel.suspensionVelocity = 0f
            return SuspensionOutput(0f, 0f, 0f)
        }
    }
}
