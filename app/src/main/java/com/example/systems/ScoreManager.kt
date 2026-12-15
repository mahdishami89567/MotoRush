package com.example.systems

import com.example.physics.PhysicsStepResult

data class StuntBanner(
    val title: String,
    val points: Int,
    val bonusCoins: Int,
    val color: Int,
)

class ScoreManager {
    var score: Int = 0
        private set
    var comboMultiplier: Int = 1
        private set
    var comboTimerSec: Float = 0f
        private set
    var stuntCount: Int = 0
        private set
    var backflipCount: Int = 0
        private set
    var frontflipCount: Int = 0
        private set
    var perfectLandingCount: Int = 0
        private set
    var stuntBonusCoins: Int = 0
        private set

    fun reset() {
        score = 0
        comboMultiplier = 1
        comboTimerSec = 0f
        stuntCount = 0
        backflipCount = 0
        frontflipCount = 0
        perfectLandingCount = 0
        stuntBonusCoins = 0
    }

    fun update(dt: Float) {
        if (comboTimerSec > 0f) {
            comboTimerSec -= dt
            if (comboTimerSec <= 0f) {
                comboMultiplier = 1
            }
        }
    }

    fun addCoinScore(coinValue: Int) {
        score += coinValue * 5
    }

    fun addDistanceScore(deltaMeters: Float) {
        if (deltaMeters > 0f) {
            score += (deltaMeters * 2f).toInt()
        }
    }

    fun evaluateLanding(result: PhysicsStepResult): List<StuntBanner> {
        if (!result.landedThisFrame) return emptyList()

        val banners = mutableListOf<StuntBanner>()
        var landedAnyStunt = false

        if (result.completedBackflips > 0) {
            landedAnyStunt = true
            backflipCount += result.completedBackflips
            stuntCount += result.completedBackflips
            val pts = 100 * result.completedBackflips * comboMultiplier
            val coins = 8 * result.completedBackflips
            score += pts
            stuntBonusCoins += coins
            val label = if (result.completedBackflips > 1) "${result.completedBackflips}x BACKFLIP!" else "BACKFLIP!"
            banners += StuntBanner(label, pts, coins, 0xFF00E5FF.toInt())
        }

        if (result.completedFrontflips > 0) {
            landedAnyStunt = true
            frontflipCount += result.completedFrontflips
            stuntCount += result.completedFrontflips
            val pts = 110 * result.completedFrontflips * comboMultiplier
            val coins = 9 * result.completedFrontflips
            score += pts
            stuntBonusCoins += coins
            val label = if (result.completedFrontflips > 1) "${result.completedFrontflips}x FRONTFLIP!" else "FRONTFLIP!"
            banners += StuntBanner(label, pts, coins, 0xFFFF6B1A.toInt())
        }

        if (result.completedJumpDistM >= 11.5f || result.completedAirTimeSec >= 1.25f) {
            landedAnyStunt = true
            stuntCount += 1
            val pts = 120 * comboMultiplier
            val coins = 6
            score += pts
            stuntBonusCoins += coins
            val label = if (result.completedJumpDistM >= 16f) "AMAZING JUMP!" else "LONG JUMP!"
            banners += StuntBanner(label, pts, coins, 0xFFFFD13B.toInt())
        }

        if (result.isPerfectLandingAngle && (result.completedAirTimeSec >= 0.65f || result.completedBackflips > 0 || result.completedFrontflips > 0)) {
            landedAnyStunt = true
            perfectLandingCount += 1
            stuntCount += 1
            val pts = 150 * comboMultiplier
            val coins = 10
            score += pts
            stuntBonusCoins += coins
            banners += StuntBanner("PERFECT LANDING!", pts, coins, 0xFF22C55E.toInt())
        }

        if (landedAnyStunt) {
            if (comboTimerSec > 0f) {
                comboMultiplier = (comboMultiplier + 1).coerceAtMost(5)
                if (comboMultiplier >= 2) {
                    banners += StuntBanner("COMBO x$comboMultiplier!", 50 * comboMultiplier, 5, 0xFFEC4899.toInt())
                }
            }
            comboTimerSec = 4.5f
        }

        return banners
    }
}
