package com.example.levels

object LevelManager {
    val totalLevels: Int get() = LevelDefinitions.allLevels.size

    fun getLevel(levelNumber: Int): LevelDefinition {
        val index = (levelNumber - 1).coerceIn(0, LevelDefinitions.allLevels.lastIndex)
        return LevelDefinitions.allLevels[index]
    }

    fun getLevelsByEnvironment(env: LevelEnvironment): List<LevelDefinition> =
        LevelDefinitions.allLevels.filter { it.environment == env }

    fun calculateStars(
        level: LevelDefinition,
        completionTimeSec: Float,
        coinsCollected: Int,
        totalCoins: Int,
        stuntsCount: Int,
        crashedCount: Int,
    ): Int {
        // Base 1 star for crossing finish line
        var stars = 1
        val coinRatio = if (totalCoins > 0) coinsCollected.toFloat() / totalCoins else 1f
        val beatTargetTime = completionTimeSec <= level.targetTimeSec * 1.18f
        val fastTime = completionTimeSec <= level.targetTimeSec

        if (beatTargetTime && (coinRatio >= 0.45f || stuntsCount >= 1)) {
            stars = 2
        }
        if (fastTime && crashedCount == 0 && (coinRatio >= 0.65f || stuntsCount >= 2)) {
            stars = 3
        }
        // Bonus: if super fast and crash-free with decent coins
        if (stars < 3 && completionTimeSec <= level.targetTimeSec * 0.9f && crashedCount == 0 && coinRatio >= 0.5f) {
            stars = 3
        }
        return stars
    }
}
