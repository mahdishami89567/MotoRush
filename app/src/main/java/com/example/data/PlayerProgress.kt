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
    LOW(0, "سبک · ۳۰"),
    MEDIUM(1, "متوسط · ۶۰"),
    HIGH(2, "زیاد · ۶۰"),
}

data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val controlSensitivity: Float = 1.0f,
    val languageCode: String = "fa",
    val controlSize:Float=1f,
)

data class PlayerProgress(
    val riderName: String = "موتورسوار",
    val avatar: Int = 0,
    val wheelDay: Long = -1L,
    val chestCount: Int = 0,
    val weekly: Long = -1L,
    val coins: Int = 250,
    val selectedBikeId: String = MotorcycleCatalog.bikes.first().id,
    val unlockedBikeIds: Set<String> = MotorcycleCatalog.starterIds,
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
        in 1..2 -> "تازه‌کار"
        in 3..5 -> "رقیب پیست"
        in 6..10 -> "موتورسوار برتر"
        in 11..18 -> "حرفه‌ای"
        in 19..29 -> "استاد موتورسواری"
        else -> "افسانهٔ موتوراش"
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

// Preserve local purchase balance and owned content when merging a cloud snapshot.
fun PlayerProgress.mergeBackup(old: PlayerProgress, restoreCoins:Boolean=false): PlayerProgress {
    val mergedRecords = (levelRecords.keys + old.levelRecords.keys).associateWith { level ->
        val a=levelRecords[level] ?: LevelRecord(level)
        val b=old.levelRecords[level] ?: LevelRecord(level)
        val times=listOf(a.bestTimeSec,b.bestTimeSec).filter { it>0 }
        a.copy(completed=a.completed||b.completed,stars=maxOf(a.stars,b.stars),bestScore=maxOf(a.bestScore,b.bestScore),
            bestTimeSec=times.minOrNull() ?: 0f)
    }
    return copy(coins=if(restoreCoins)maxOf(coins,old.coins) else coins, highestUnlockedLevel=maxOf(highestUnlockedLevel,old.highestUnlockedLevel),
        unlockedBikeIds=unlockedBikeIds+old.unlockedBikeIds, unlockedCustomItems=unlockedCustomItems+old.unlockedCustomItems,
        bikeUpgrades=old.bikeUpgrades+bikeUpgrades, bikeCustomizations=old.bikeCustomizations+bikeCustomizations,
        levelRecords=mergedRecords, unlockedAchievements=unlockedAchievements+old.unlockedAchievements,
        claimedAchievements=claimedAchievements+old.claimedAchievements, wheelDay=maxOf(wheelDay,old.wheelDay),
        lastDailyRewardEpochDay=maxOf(lastDailyRewardEpochDay,old.lastDailyRewardEpochDay),
        dailyStreak=maxOf(dailyStreak,old.dailyStreak), chestCount=maxOf(chestCount,old.chestCount),
        weekly=maxOf(weekly,old.weekly), totalLevelsCompleted=maxOf(totalLevelsCompleted,old.totalLevelsCompleted),
        totalDistanceMeters=maxOf(totalDistanceMeters,old.totalDistanceMeters),highestScore=maxOf(highestScore,old.highestScore),
        totalCoinsCollected=maxOf(totalCoinsCollected,old.totalCoinsCollected),totalScoreAccumulated=maxOf(totalScoreAccumulated,old.totalScoreAccumulated),
        totalStunts=maxOf(totalStunts,old.totalStunts),totalBackflips=maxOf(totalBackflips,old.totalBackflips),
        totalFrontflips=maxOf(totalFrontflips,old.totalFrontflips),totalPerfectLandings=maxOf(totalPerfectLandings,old.totalPerfectLandings),
        totalCrashes=maxOf(totalCrashes,old.totalCrashes),tutorialCompleted=tutorialCompleted||old.tutorialCompleted)
}
