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
        worldX = startX
        worldY = startY + 0.48f
        pixelsPerMeter = scaleFor(viewWidthPx, viewHeightPx)
        shakeIntensity = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
    }

    private fun scaleFor(width: Int, height: Int): Float =
        minOf(width.coerceAtLeast(1) / 7.8f, height.coerceAtLeast(1) / 6.1f)

    fun triggerShake(intensity: Float) {
        shakeIntensity = maxOf(shakeIntensity, intensity.coerceIn(0f, 1.2f))
    }

    fun update(bike: Motorcycle, viewWidthPx: Int, viewHeightPx: Int, dt: Float) {
        val speed = (kotlin.math.abs(bike.vx) / 28f).coerceIn(0f, 1f)
        val jump = if (bike.isAirborne) (bike.airTimeSec / 1.2f).coerceIn(0f, 1f) else 0f
        val base = scaleFor(viewWidthPx, viewHeightPx)
        val target = base * (1f - 0.22f * speed - 0.10f * jump)
        pixelsPerMeter += (target - pixelsPerMeter) * (4.2f * dt).coerceIn(0f, 1f)
        pixelsPerMeter = pixelsPerMeter.coerceIn(base * 0.68f, base)

        // Anchor in screen space so portrait phones never lose the rear wheel.
        val span = viewWidthPx / pixelsPerMeter
        worldX = bike.x + span * speed * 0.035f
        val height = viewHeightPx / pixelsPerMeter
        val targetY = bike.y + (bike.vy * 0.045f).coerceIn(-0.65f, 0.65f)
        worldY += (targetY - worldY) * (7f * dt).coerceIn(0f, 1f)
        worldY = worldY.coerceIn(bike.y - height * 0.13f, bike.y + height * 0.07f)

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
