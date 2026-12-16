package com.example.game

enum class PlayPhase {
    PLAYING,
    PAUSED,
    CRASHED,
    VICTORY
}

enum class TutorialStep(val headline: String, val detail: String) {
    ACCELERATE("STEP 1: THROTTLE", "Hold the RIGHT side of the screen to accelerate!"),
    BRAKE("STEP 2: BRAKE & CONTROL", "Hold the LEFT side to brake or slow down before drops."),
    AIR_FLIPS("STEP 3: STUNT FLIPS", "Hold BACK or FRONT flip buttons in mid-air to earn bonus coins!"),
    COMPLETED("ALL SET!", "Reach the checkered finish arch to win stars!"),
}

data class GameHudState(
    val levelNumber: Int = 1,
    val levelTitle: String = "",
    val environmentName: String = "",
    val isTutorial: Boolean = false,
    val tutorialStep: TutorialStep = TutorialStep.COMPLETED,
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
