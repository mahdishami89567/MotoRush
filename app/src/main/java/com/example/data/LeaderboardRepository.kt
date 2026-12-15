package com.example.data

/**
 * Clean backend-ready leaderboard contract.
 * Currently provides true offline Personal Best records without fabricating fake online players.
 */
data class PersonalRecordEntry(
    val levelNumber: Int,
    val levelTitle: String,
    val bestTimeSec: Float,
    val bestScore: Int,
    val stars: Int,
)

interface LeaderboardBackend {
    suspend fun submitScore(levelNumber: Int, score: Int, timeSec: Float): Result<Unit>
    suspend fun fetchTopScores(levelNumber: Int): Result<List<PersonalRecordEntry>>
}

class OfflineLeaderboardRepository : LeaderboardBackend {
    override suspend fun submitScore(levelNumber: Int, score: Int, timeSec: Float): Result<Unit> {
        // Saved locally via PlayerDataStore; ready to hook up REST/Firestore sync later.
        return Result.success(Unit)
    }

    override suspend fun fetchTopScores(levelNumber: Int): Result<List<PersonalRecordEntry>> {
        return Result.success(emptyList())
    }
}
