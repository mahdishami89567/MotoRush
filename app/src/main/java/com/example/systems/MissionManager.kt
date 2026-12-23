package com.example.systems

import com.example.data.MissionProgress
import com.example.data.PlayerProgress

enum class MissionType {
    COLLECT_COINS,
    COMPLETE_LEVELS,
    PERFORM_BACKFLIPS,
    CRASH_FREE_FINISH,
    PERFECT_LANDINGS
}

data class DailyMissionDef(
    val id: String,
    val title: String,
    val type: MissionType,
    val target: Int,
    val rewardCoins: Int,
)

object MissionManager {
    private val missionPool = listOf(
        DailyMissionDef("m_coins_50", "۵۰ سکه در مسیر جمع کن", MissionType.COLLECT_COINS, 50, 90),
        DailyMissionDef("m_levels_3", "۳ مرحله را تمام کن", MissionType.COMPLETE_LEVELS, 3, 120),
        DailyMissionDef("m_backflips_5", "۵ چرخش عقب انجام بده", MissionType.PERFORM_BACKFLIPS, 5, 110),
        DailyMissionDef("m_clean_1", "یک مرحله را بدون تصادف تمام کن", MissionType.CRASH_FREE_FINISH, 1, 100),
        DailyMissionDef("m_perfect_3", "۳ فرود بی‌نقص داشته باش", MissionType.PERFECT_LANDINGS, 3, 130),
        DailyMissionDef("m_coins_100", "۱۰۰ سکه در مسیر جمع کن", MissionType.COLLECT_COINS, 100, 160),
    )

    fun currentEpochDay(nowMillis: Long = System.currentTimeMillis()): Long =
        nowMillis / 86_400_000L

    fun activeMissionsForDay(epochDay: Long): List<DailyMissionDef> {
        val offset = ((epochDay % missionPool.size) + missionPool.size).toInt() % missionPool.size
        return List(4) { i -> missionPool[(offset + i) % missionPool.size] }
    }

    fun ensureMissionsForToday(progress: PlayerProgress, today: Long = currentEpochDay()): PlayerProgress {
        if (progress.missionEpochDay == today && progress.missions.isNotEmpty()) {
            return progress
        }
        val active = activeMissionsForDay(today)
        val fresh = active.associate { it.id to MissionProgress(id = it.id, progress = 0, claimed = false) }
        return progress.copy(missionEpochDay = today, missions = fresh)
    }

    fun recordRunProgress(
        progress: PlayerProgress,
        coinsCollected: Int,
        levelCompleted: Boolean,
        backflips: Int,
        perfectLandings: Int,
        crashFreeFinish: Boolean,
        today: Long = currentEpochDay(),
    ): PlayerProgress {
        val synced = ensureMissionsForToday(progress, today)
        val activeDefs = activeMissionsForDay(today).associateBy { it.id }
        val updated = synced.missions.toMutableMap()

        for ((id, m) in synced.missions) {
            val def = activeDefs[id] ?: continue
            val delta = when (def.type) {
                MissionType.COLLECT_COINS -> coinsCollected
                MissionType.COMPLETE_LEVELS -> if (levelCompleted) 1 else 0
                MissionType.PERFORM_BACKFLIPS -> backflips
                MissionType.CRASH_FREE_FINISH -> if (levelCompleted && crashFreeFinish) 1 else 0
                MissionType.PERFECT_LANDINGS -> perfectLandings
            }
            if (delta > 0) {
                updated[id] = m.copy(progress = (m.progress + delta).coerceAtMost(def.target))
            }
        }
        return synced.copy(missions = updated)
    }
}
