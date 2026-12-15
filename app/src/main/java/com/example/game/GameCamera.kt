package com.example.game

import com.example.entities.Motorcycle
import kotlin.math.sin

class GameCamera {
    var worldX: Float = 0f
        private set
    var worldY: Float = 1.5f
        private set
    var pixelsPerMeter: Float = 32f
        private set

    private var shakeIntensity: Float = 0f
    private var shakeTime: Float = 0f
    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set

    fun reset(startX: Float, startY: Float, viewWidthPx: Int, viewHeightPx: Int) {
        worldX = startX + 4.5f
        worldY = startY + 2.0f
        val minDim = minOf(viewWidthPx, viewHeightPx).coerceAtLeast(360)
        pixelsPerMeter = (minDim / 15.5f).coerceIn(22f, 46f)
        shakeIntensity = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
    }

    fun triggerShake(intensity: Float) {
        shakeIntensity = maxOf(shakeIntensity, intensity.coerceIn(0f, 1.2f))
    }

    fun update(bike: Motorcycle, viewWidthPx: Int, viewHeightPx: Int, dt: Float) {
        val basePpm = (minOf(viewWidthPx, viewHeightPx).coerceAtLeast(360) / 15.5f).coerceIn(22f, 46f)
        // Dynamic zoom out slightly at high speed or big air jumps so upcoming landings remain visible
        val speedFactor = (kotlin.math.abs(bike.vx) / 30f).coerceIn(0f, 1f)
        val airFactor = if (bike.isAirborne) (bike.airTimeSec * 0.45f).coerceIn(0f, 0.35f) else 0f
        val targetPpm = basePpm * (1f - speedFactor * 0.14f - airFactor * 0.12f)
        pixelsPerMeter += (targetPpm - pixelsPerMeter) * (4.2f * dt).coerceAtMost(1f)

        // Comfortable look-ahead keeping rider near left-center of screen
        val lookAheadX = 3.8f + (bike.vx * 0.16f).coerceIn(-1.5f, 5.2f)
        val targetX = bike.x + lookAheadX
        val targetY = bike.y + 1.6f + (bike.vy * 0.06f).coerceIn(-1.2f, 2.5f)

        val smoothX = (7.5f * dt).coerceAtMost(1f)
        val smoothY = (5.2f * dt).coerceAtMost(1f)
        worldX += (targetX - worldX) * smoothX
        worldY += (targetY - worldY) * smoothY

        if (shakeIntensity > 0.01f) {
            shakeTime += dt * 55f
            shakeOffsetX = sin(shakeTime * 1.7f) * shakeIntensity * 14f
            shakeOffsetY = sin(shakeTime * 2.3f) * shakeIntensity * 14f
            shakeIntensity *= (1f - 6.5f * dt).coerceAtLeast(0f)
        } else {
            shakeOffsetX = 0f
            shakeOffsetY = 0f
        }
    }

    fun toScreenX(wx: Float, viewWidthPx: Int): Float =
        viewWidthPx * 0.34f + (wx - worldX) * pixelsPerMeter + shakeOffsetX

    fun toScreenY(wy: Float, viewHeightPx: Int): Float =
        viewHeightPx * 0.58f - (wy - worldY) * pixelsPerMeter + shakeOffsetY
}
