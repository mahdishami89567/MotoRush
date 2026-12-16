package com.example.systems

import com.example.data.PlayerProgress

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val targetValue: Int,
    val progressSelector: (PlayerProgress) -> Int,
)

object AchievementManager {
    val definitions: List<AchievementDef> = listOf(
        AchievementDef(
            id = "first_ride",
            title = "First Ride",
            description = "Complete your first level",
            rewardCoins = 50,
            targetValue = 1,
            progressSelector = { it.totalLevelsCompleted },
        ),
        AchievementDef(
            id = "first_backflip",
            title = "First Backflip",
            description = "Land a clean backflip",
            rewardCoins = 75,
            targetValue = 1,
            progressSelector = { it.totalBackflips },
        ),
        AchievementDef(
            id = "frontflip_pro",
            title = "Frontflip Pro",
            description = "Land 5 frontflips",
            rewardCoins = 120,
            targetValue = 5,
            progressSelector = { it.totalFrontflips },
        ),
        AchievementDef(
            id = "coin_collector",
            title = "Coin Collector",
            description = "Collect 500 coins on tracks",
            rewardCoins = 150,
            targetValue = 500,
            progressSelector = { it.totalCoinsCollected },
        ),
        AchievementDef(
            id = "perfect_rider",
            title = "Perfect Rider",
            description = "Land 10 perfect landings",
            rewardCoins = 180,
            targetValue = 10,
            progressSelector = { it.totalPerfectLandings },
        ),
        AchievementDef(
            id = "stunt_legend",
            title = "Stunt Legend",
            description = "Perform 50 total stunts",
            rewardCoins = 250,
            targetValue = 50,
            progressSelector = { it.totalStunts },
        ),
        AchievementDef(
            id = "speed_master",
            title = "Speed Master",
            description = "Reach a single-run score of 2,500",
            rewardCoins = 220,
            targetValue = 2500,
            progressSelector = { it.highestScore },
        ),
        AchievementDef(
            id = "garage_collector",
            title = "Garage Collector",
            description = "Unlock 6 different superbikes",
            rewardCoins = 350,
            targetValue = 6,
            progressSelector = { it.unlockedBikeIds.size },
        ),
        AchievementDef(
            id = "full_collection",
            title = "Dream Garage",
            description = "Unlock all 12 legendary motorcycles",
            rewardCoins = 1000,
            targetValue = 12,
            progressSelector = { it.unlockedBikeIds.size },
        ),
        AchievementDef(
            id = "star_hunter",
            title = "Star Hunter",
            description = "Earn 45 total stars across levels",
            rewardCoins = 350,
            targetValue = 45,
            progressSelector = { it.totalStars() },
        ),
        AchievementDef(
            id = "level_champion",
            title = "Level Champion",
            description = "Complete all 30 levels",
            rewardCoins = 750,
            targetValue = 30,
            progressSelector = { it.levelRecords.values.count { r -> r.completed } },
        ),
    )

    fun evaluateUnlocks(progress: PlayerProgress): Set<String> {
        val unlocked = progress.unlockedAchievements.toMutableSet()
        for (def in definitions) {
            if (def.progressSelector(progress) >= def.targetValue) {
                unlocked.add(def.id)
            }
        }
        return unlocked
    }
}
