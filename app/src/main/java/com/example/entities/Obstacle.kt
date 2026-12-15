package com.example.entities

enum class ObstacleType {
    MOVING_PLATFORM,
    SPINNING_SAW,
    BOOST_PAD,
    BOUNCE_RAMP
}

data class Obstacle(
    val type: ObstacleType,
    val baseX: Float,
    val baseY: Float,
    val width: Float,
    val height: Float,
    val moveRangeX: Float = 0f,
    val moveRangeY: Float = 0f,
    val moveSpeed: Float = 1.5f,
    val phaseOffset: Float = 0f,
    var currentX: Float = baseX,
    var currentY: Float = baseY,
    var rotationRad: Float = 0f,
) {
    fun update(timeSec: Float) {
        val s = kotlin.math.sin(timeSec * moveSpeed + phaseOffset)
        currentX = baseX + moveRangeX * s
        currentY = baseY + moveRangeY * s
        if (type == ObstacleType.SPINNING_SAW) {
            rotationRad = timeSec * 5.2f
        }
    }
}
