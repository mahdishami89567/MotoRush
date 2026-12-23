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
            title = "اولین سواری",
            description = "اولین مرحله را تمام کن",
            rewardCoins = 50,
            targetValue = 1,
            progressSelector = { it.totalLevelsCompleted },
        ),
        AchievementDef(
            id = "first_backflip",
            title = "اولین چرخش عقب",
            description = "یک چرخش عقب با فرود سالم انجام بده",
            rewardCoins = 75,
            targetValue = 1,
            progressSelector = { it.totalBackflips },
        ),
        AchievementDef(
            id = "frontflip_pro",
            title = "استاد چرخش جلو",
            description = "۵ چرخش جلو انجام بده",
            rewardCoins = 120,
            targetValue = 5,
            progressSelector = { it.totalFrontflips },
        ),
        AchievementDef(
            id = "coin_collector",
            title = "شکارچی سکه",
            description = "۵۰۰ سکه در مسیرها جمع کن",
            rewardCoins = 150,
            targetValue = 500,
            progressSelector = { it.totalCoinsCollected },
        ),
        AchievementDef(
            id = "perfect_rider",
            title = "موتورسوار بی‌نقص",
            description = "۱۰ فرود بی‌نقص داشته باش",
            rewardCoins = 180,
            targetValue = 10,
            progressSelector = { it.totalPerfectLandings },
        ),
        AchievementDef(
            id = "stunt_legend",
            title = "اسطورهٔ حرکات نمایشی",
            description = "۵۰ حرکت نمایشی انجام بده",
            rewardCoins = 250,
            targetValue = 50,
            progressSelector = { it.totalStunts },
        ),
        AchievementDef(
            id = "speed_master",
            title = "استاد سرعت",
            description = "در یک مسابقه ۲۵۰۰ امتیاز بگیر",
            rewardCoins = 220,
            targetValue = 2500,
            progressSelector = { it.highestScore },
        ),
        AchievementDef(
            id = "garage_collector",
            title = "کلکسیونر",
            description = "۶ موتور متفاوت باز کن",
            rewardCoins = 350,
            targetValue = 6,
            progressSelector = { it.unlockedBikeIds.size },
        ),
        AchievementDef(
            id = "full_collection",
            title = "گاراژ رؤیایی",
            description = "همهٔ موتورها را باز کن",
            rewardCoins = 1000,
            targetValue = com.example.entities.MotorcycleCatalog.bikes.size,
            progressSelector = { it.unlockedBikeIds.size },
        ),
        AchievementDef(
            id = "star_hunter",
            title = "شکارچی ستاره",
            description = "در مجموع ۴۵ ستاره بگیر",
            rewardCoins = 350,
            targetValue = 45,
            progressSelector = { it.totalStars() },
        ),
        AchievementDef(
            id = "level_champion",
            title = "قهرمان مراحل",
            description = "هر ۱۳۰ مرحله را تمام کن",
            rewardCoins = 750,
            targetValue = com.example.levels.LevelManager.totalLevels,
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
