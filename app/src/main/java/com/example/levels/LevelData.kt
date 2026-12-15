package com.example.levels

import com.example.entities.Coin
import com.example.entities.Obstacle

data class TerrainGap(
    val startX: Float,
    val endX: Float,
    val pitDepthY: Float = -18f,
)

data class HighPlatform(
    val startX: Float,
    val endX: Float,
    val startY: Float,
    val endY: Float,
)

data class LevelDefinition(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val environment: LevelEnvironment,
    val difficulty: Int, // 1..5
    val isTutorial: Boolean = false,
    val isSpecialChallenge: Boolean = false,
    val finishX: Float,
    val targetTimeSec: Float,
    val baseRewardCoins: Int,
    val terrainX: FloatArray,
    val terrainY: FloatArray,
    val gaps: List<TerrainGap>,
    val highPlatforms: List<HighPlatform>,
    val obstacles: List<Obstacle>,
    val coins: List<Coin>,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LevelDefinition) return false
        return levelNumber == other.levelNumber
    }

    override fun hashCode(): Int = levelNumber
}
