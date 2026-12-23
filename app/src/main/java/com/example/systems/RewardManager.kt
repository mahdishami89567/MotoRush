package com.example.systems

import com.example.data.PlayerProgress

data class DailyRewardTier(
    val day: Int,
    val coins: Int,
    val isMilestone: Boolean = false,
    val label: String,
)

object RewardManager {
    val tiers: List<DailyRewardTier> = listOf(
        DailyRewardTier(1, 75, false, "روز ۱"),
        DailyRewardTier(2, 110, false, "روز ۲"),
        DailyRewardTier(3, 150, false, "روز ۳"),
        DailyRewardTier(4, 200, false, "روز ۴"),
        DailyRewardTier(5, 260, false, "روز ۵"),
        DailyRewardTier(6, 340, false, "روز ۶"),
        DailyRewardTier(7, 600, true, "رکورد تازه!"),
    )

    fun currentEpochDay(nowMillis: Long = System.currentTimeMillis()): Long =
        nowMillis / 86_400_000L

    fun canClaimToday(progress: PlayerProgress, today: Long = currentEpochDay()): Boolean =
        progress.lastDailyRewardEpochDay < today

    fun nextClaimDayIndex(progress: PlayerProgress, today: Long = currentEpochDay()): Int {
        if (progress.lastDailyRewardEpochDay < 0L) return 0
        val daysSince = today - progress.lastDailyRewardEpochDay
        val currentStreak = when {
            daysSince == 0L -> progress.dailyStreak
            daysSince == 1L -> progress.dailyStreak
            else -> 0
        }
        return if (daysSince == 0L) {
            ((currentStreak - 1).coerceAtLeast(0)) % 7
        } else {
            currentStreak % 7
        }
    }

    fun claimDailyReward(progress: PlayerProgress, today: Long = currentEpochDay()): Pair<PlayerProgress, Int>? {
        if (!canClaimToday(progress, today)) return null
        val daysSince = if (progress.lastDailyRewardEpochDay < 0L) 999L else today - progress.lastDailyRewardEpochDay
        val newStreak = if (daysSince == 1L) progress.dailyStreak + 1 else 1
        val tierIndex = (newStreak - 1) % tiers.size
        val rewardCoins = tiers[tierIndex].coins
        val updated = progress.copy(
            coins = CoinManager.credit(progress.coins, rewardCoins),
            lastDailyRewardEpochDay = today,
            dailyStreak = newStreak,
        )
        return updated to rewardCoins
    }
}
