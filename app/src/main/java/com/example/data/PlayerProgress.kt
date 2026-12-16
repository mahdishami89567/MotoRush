package com.example.data

import com.example.entities.BikeCustomization
import com.example.entities.BikeUpgrades
import com.example.entities.BodySkinStyle
import com.example.entities.CustomizationCatalog
import com.example.entities.MotorcycleCatalog
import com.example.entities.SpeedEffectStyle
import com.example.entities.TireTrailStyle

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
    val coins: Int = 250,
    val selectedBikeId: String = MotorcycleCatalog.bikes.first().id,
    val unlockedBikeIds: Set<String> = setOf(MotorcycleCatalog.bikes.first().id),
    val bikeUpgrades: Map<String, BikeUpgrades> = emptyMap(),
    val bikeCustomizations: Map<String, BikeCustomization> = emptyMap(),
    val unlockedCustomItems: Set<String> = defaultUnlockedCustomItems(),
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
    val totalScoreAccumulated: Long = 0L,
    val tutorialCompleted: Boolean = false,
    val lastDailyRewardEpochDay: Long = -1L,
    val dailyStreak: Int = 0,
    val missionEpochDay: Long = -1L,
    val missions: Map<String, MissionProgress> = emptyMap(),
    val settings: GameSettings = GameSettings(),
) {
    fun totalStars(): Int = levelRecords.values.sumOf { it.stars }

    fun customizationFor(bikeId: String): BikeCustomization =
        bikeCustomizations[bikeId] ?: BikeCustomization()

    fun totalXp(): Int =
        (totalLevelsCompleted * 120) +
            (totalStars() * 55) +
            (totalStunts * 25) +
            (totalCoinsCollected * 2) +
            (totalDistanceMeters / 12f).toInt()

    fun playerLevel(): Int = 1 + (totalXp() / 250)

    fun levelProgressFraction(): Float = ((totalXp() % 250) / 250f).coerceIn(0f, 1f)

    fun playerRankTitle(): String = when (playerLevel()) {
        in 1..2 -> "Street Rookie"
        in 3..5 -> "Track Challenger"
        in 6..10 -> "Apex Rider"
        in 11..18 -> "Stunt Pro"
        in 19..29 -> "Superbike Ace"
        else -> "MotoRush Legend"
    }

    companion object {
        fun defaultUnlockedCustomItems(): Set<String> {
            val free = mutableSetOf<String>()
            CustomizationCatalog.bodyColors.filter { it.price == 0 }.forEach { free.add(it.id) }
            CustomizationCatalog.rimColors.filter { it.price == 0 }.forEach { free.add(it.id) }
            CustomizationCatalog.riderOutfits.filter { it.price == 0 }.forEach { free.add(it.id) }
            CustomizationCatalog.helmets.filter { it.price == 0 }.forEach { free.add(it.id) }
            BodySkinStyle.entries.filter { it.price == 0 }.forEach { free.add("skin_${it.id}") }
            TireTrailStyle.entries.filter { it.price == 0 }.forEach { free.add("trail_${it.id}") }
            SpeedEffectStyle.entries.filter { it.price == 0 }.forEach { free.add("speed_${it.id}") }
            return free
        }
    }
}
