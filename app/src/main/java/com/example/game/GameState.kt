package com.example.game

enum class PlayPhase {
    PLAYING,
    PAUSED,
    CRASHED,
    VICTORY
}

data class GameHudState(
    val levelNumber: Int = 1,
    val levelTitle: String = "",
    val environmentName: String = "",
    val isTutorial: Boolean = false,
    val phase: PlayPhase = PlayPhase.PLAYING,
    val elapsedTimeSec: Float = 0f,
    val targetTimeSec: Float = 15f,
    val progressFraction: Float = 0f,
    val speedKmh: Int = 0,
    val coinsCollected: Int = 0,
    val totalCoinsInLevel: Int = 0,
    val score: Int = 0,
    val comboMultiplier: Int = 1,
    val stuntCount: Int = 0,
    val backflips: Int = 0,
    val frontflips: Int = 0,
    val perfectLandings: Int = 0,
    val earnedStars: Int = 0,
    val totalEarnedCoins: Int = 0,
    val crashReason: String = "",
    val isAirborne: Boolean = false,
    val activeThrottle: Boolean = false,
    val activeBrake: Boolean = false,
    val activeTiltBack: Boolean = false,
    val activeTiltFront: Boolean = false,
)
