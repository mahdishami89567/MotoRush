package com.example.game

enum class PlayPhase {
    PLAYING,
    PAUSED,
    CRASHED,
    VICTORY
}

enum class TutorialStep(val headline: String, val detail: String) {
    ACCELERATE("۱. گاز دادن", "برای گاز دادن سمت راست صفحه را نگه دار!"),
    BRAKE("۲. ترمز و کنترل", "برای ترمز قبل از سرازیری سمت چپ را نگه دار."),
    AIR_FLIPS("۳. چرخش در هوا", "برای سکهٔ بیشتر در هوا دکمهٔ عقب یا جلو را نگه دار."),
    COMPLETED("آماده‌ای!", "از خط پایان شطرنجی رد شو تا ستاره بگیری!"),
}

data class GameHudState(
    val ride: Ride = Ride.STORY,
    val status: String = "",
    val nitro: Int = 100,
    val checkpoint: Boolean = false,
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
    val controlSize:Float=1f,
    val activeThrottle: Boolean = false,
    val activeBrake: Boolean = false,
    val activeTiltBack: Boolean = false,
    val activeTiltFront: Boolean = false,
)

enum class Ride(val title:String) {
    STORY("مراحل"), RACE("رقابت با سه حریف"), CHASE("فرار از پلیس"),
    PRACTICE("پیست تمرین"), FREE("سواری آزاد"), ENDLESS("بی‌پایان"), DUEL("رقابت دونفره"), CUP("جام هفته")
}
