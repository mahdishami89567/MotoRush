package com.example.data

import com.example.entities.BikeUpgrades
import com.example.entities.MotorcycleCatalog

data class LevelRecord(
    val levelNumber: Int,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestTimeSec: Float = 0f,
    val bestScore: Int = 0,
)

data class MissionProgress(
    val id: String,
    val progress: Int = 0,
    val claimed: Boolean = false,
)

enum class GraphicsQuality(val level: Int, val label: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HIGH(2, "High"),
}

data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val controlSensitivity: Float = 1.0f,
    val languageCode: String = "en",
)

data class PlayerProgress(
    val coins: Int = 150,
    val selectedBikeId: String = MotorcycleCatalog.bikes.first().id,
    val unlockedBikeIds: Set<String> = setOf(MotorcycleCatalog.bikes.first().id),
    val bikeUpgrades: Map<String, BikeUpgrades> = emptyMap(),
    val bikeCustomColors: Map<String, Int> = emptyMap(),
    val highestUnlockedLevel: Int = 1,
    val levelRecords: Map<Int, LevelRecord> = emptyMap(),
    val unlockedAchievements: Set<String> = emptySet(),
    val claimedAchievements: Set<String> = emptySet(),
    val totalDistanceMeters: Float = 0f,
    val totalLevelsCompleted: Int = 0,
    val totalCoinsCollected: Int = 0,
    val totalStunts: Int = 0,
    val totalBackflips: Int = 0,
    val totalFrontflips: Int = 0,
    val totalPerfectLandings: Int = 0,
    val totalCrashes: Int = 0,
    val highestScore: Int = 0,
    val lastDailyRewardEpochDay: Long = -1L,
    val dailyStreak: Int = 0,
    val missionEpochDay: Long = -1L,
    val missions: Map<String, MissionProgress> = emptyMap(),
    val settings: GameSettings = GameSettings(),
) {
    fun totalStars(): Int = levelRecords.values.sumOf { it.stars }
}
