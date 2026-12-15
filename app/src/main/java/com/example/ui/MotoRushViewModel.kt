package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicManager
import com.example.audio.SoundManager
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.LevelRecord
import com.example.data.PlayerDataStore
import com.example.data.PlayerProgress
import com.example.data.SettingsRepository
import com.example.entities.BikeUpgrades
import com.example.entities.MotorcycleCatalog
import com.example.entities.UpgradeCategory
import com.example.game.GameEngine
import com.example.levels.LevelManager
import com.example.systems.AchievementManager
import com.example.systems.CoinManager
import com.example.systems.MissionManager
import com.example.systems.RewardManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MotoRushViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = PlayerDataStore(application)
    private val settingsRepo = SettingsRepository(dataStore)
    val soundManager = SoundManager(application)
    val musicManager = MusicManager()

    val progress: StateFlow<PlayerProgress> = dataStore.progressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProgress())

    private val _activeLevelNumber = MutableStateFlow(1)
    val activeLevelNumber: StateFlow<Int> = _activeLevelNumber.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val gameEngine: GameEngine = GameEngine(
        soundManager = soundManager,
        onLevelCompleted = { result -> handleLevelCompleted(result) },
        onGameOver = { result -> handleGameOver(result) },
    )

    init {
        viewModelScope.launch {
            dataStore.updateProgress { MissionManager.ensureMissionsForToday(it) }
        }
        viewModelScope.launch {
            progress.collect { p ->
                soundManager.sfxEnabled = p.settings.sfxEnabled
                soundManager.vibrationEnabled = p.settings.vibrationEnabled
                musicManager.musicEnabled = p.settings.musicEnabled
                gameEngine.graphicsQuality = p.settings.graphicsQuality.level
                gameEngine.controlSensitivity = p.settings.controlSensitivity
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun startLevel(levelNumber: Int) {
        val p = progress.value
        val clampedLevel = levelNumber.coerceIn(1, LevelManager.totalLevels)
        _activeLevelNumber.value = clampedLevel
        val bikeSpec = MotorcycleCatalog.byId(p.selectedBikeId)
        val upgrades = p.bikeUpgrades[bikeSpec.id] ?: BikeUpgrades()
        val customColor = p.bikeCustomColors[bikeSpec.id]
        gameEngine.loadLevel(clampedLevel, bikeSpec, upgrades, customColor)
    }

    fun restartCurrentLevel() {
        startLevel(_activeLevelNumber.value)
    }

    fun onAppBackground() {
        gameEngine.pause()
        soundManager.pauseEngineLoop()
        musicManager.pause()
    }

    fun onAppForeground() {
        musicManager.resume()
    }

    override fun onCleared() {
        soundManager.stopAll()
        musicManager.stop()
        super.onCleared()
    }

    private fun handleLevelCompleted(result: GameEngine.LevelFinishResult) {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val earnedTotal = result.baseLevelCoins + result.coinsCollected + result.stuntBonusCoins
                val existing = current.levelRecords[result.levelNumber]
                val updatedRecord = LevelRecord(
                    levelNumber = result.levelNumber,
                    completed = true,
                    stars = maxOf(existing?.stars ?: 0, result.stars),
                    bestTimeSec = if (existing == null || existing.bestTimeSec <= 0f) {
                        result.completionTimeSec
                    } else {
                        minOf(existing.bestTimeSec, result.completionTimeSec)
                    },
                    bestScore = maxOf(existing?.bestScore ?: 0, result.score),
                )
                val nextUnlocked = if (result.levelNumber >= current.highestUnlockedLevel && result.levelNumber < LevelManager.totalLevels) {
                    result.levelNumber + 1
                } else {
                    current.highestUnlockedLevel
                }
                val newRecords = current.levelRecords + (result.levelNumber to updatedRecord)
                var next = current.copy(
                    coins = CoinManager.credit(current.coins, earnedTotal),
                    highestUnlockedLevel = nextUnlocked,
                    levelRecords = newRecords,
                    totalDistanceMeters = current.totalDistanceMeters + result.distanceMeters,
                    totalLevelsCompleted = current.totalLevelsCompleted + 1,
                    totalCoinsCollected = current.totalCoinsCollected + (result.coinsCollected / 5).coerceAtLeast(0),
                    totalStunts = current.totalStunts + result.stuntsCount,
                    totalBackflips = current.totalBackflips + result.backflips,
                    totalFrontflips = current.totalFrontflips + result.frontflips,
                    totalPerfectLandings = current.totalPerfectLandings + result.perfectLandings,
                    highestScore = maxOf(current.highestScore, result.score),
                )
                next = MissionManager.recordRunProgress(
                    progress = next,
                    coinsCollected = (result.coinsCollected / 5).coerceAtLeast(0),
                    levelCompleted = true,
                    backflips = result.backflips,
                    perfectLandings = result.perfectLandings,
                    crashFreeFinish = result.crashFree,
                )
                next.copy(unlockedAchievements = AchievementManager.evaluateUnlocks(next))
            }
        }
    }

    private fun handleGameOver(result: GameEngine.LevelFailResult) {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                var next = current.copy(
                    coins = CoinManager.credit(current.coins, result.coinsCollected),
                    totalDistanceMeters = current.totalDistanceMeters + result.distanceMeters,
                    totalCoinsCollected = current.totalCoinsCollected + (result.coinsCollected / 5).coerceAtLeast(0),
                    totalCrashes = current.totalCrashes + 1,
                    highestScore = maxOf(current.highestScore, result.score),
                )
                next = MissionManager.recordRunProgress(
                    progress = next,
                    coinsCollected = (result.coinsCollected / 5).coerceAtLeast(0),
                    levelCompleted = false,
                    backflips = 0,
                    perfectLandings = 0,
                    crashFreeFinish = false,
                )
                next.copy(unlockedAchievements = AchievementManager.evaluateUnlocks(next))
            }
        }
    }

    fun selectOrBuyBike(bikeId: String) {
        val spec = MotorcycleCatalog.byId(bikeId)
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                if (bikeId in current.unlockedBikeIds) {
                    soundManager.playClick()
                    current.copy(selectedBikeId = bikeId)
                } else {
                    val newBalance = CoinManager.spend(current.coins, spec.price)
                    if (newBalance == null) {
                        _toastMessage.value = "Need ${spec.price - current.coins} more coins!"
                        current
                    } else {
                        soundManager.playStunt()
                        _toastMessage.value = "${spec.name} unlocked!"
                        val updated = current.copy(
                            coins = newBalance,
                            unlockedBikeIds = current.unlockedBikeIds + bikeId,
                            selectedBikeId = bikeId,
                        )
                        updated.copy(unlockedAchievements = AchievementManager.evaluateUnlocks(updated))
                    }
                }
            }
        }
    }

    fun setBikeCustomColor(bikeId: String, colorInt: Int) {
        soundManager.playClick()
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                current.copy(bikeCustomColors = current.bikeCustomColors + (bikeId to colorInt))
            }
        }
    }

    fun upgradeBike(bikeId: String, category: UpgradeCategory) {
        val spec = MotorcycleCatalog.byId(bikeId)
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                if (bikeId !in current.unlockedBikeIds) return@updateProgress current
                val curUp = current.bikeUpgrades[bikeId] ?: BikeUpgrades()
                val curLvl = curUp.levelOf(category)
                if (curLvl >= BikeUpgrades.MAX_UPGRADE_LEVEL) return@updateProgress current
                val cost = spec.upgradeCost(category, curLvl)
                val newBalance = CoinManager.spend(current.coins, cost)
                if (newBalance == null) {
                    _toastMessage.value = "Need ${cost - current.coins} more coins!"
                    current
                } else {
                    soundManager.playCoin()
                    current.copy(
                        coins = newBalance,
                        bikeUpgrades = current.bikeUpgrades + (bikeId to curUp.withUpgraded(category)),
                    )
                }
            }
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val claimed = RewardManager.claimDailyReward(current)
                if (claimed == null) {
                    _toastMessage.value = "Daily reward already claimed today!"
                    current
                } else {
                    soundManager.playVictory()
                    _toastMessage.value = "+${claimed.second} Coins claimed!"
                    claimed.first
                }
            }
        }
    }

    fun claimMissionReward(missionId: String) {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val today = MissionManager.currentEpochDay()
                val synced = MissionManager.ensureMissionsForToday(current, today)
                val def = MissionManager.activeMissionsForDay(today).firstOrNull { it.id == missionId }
                    ?: return@updateProgress synced
                val prog = synced.missions[missionId] ?: return@updateProgress synced
                if (prog.claimed || prog.progress < def.target) return@updateProgress synced

                soundManager.playVictory()
                _toastMessage.value = "Mission complete! +${def.rewardCoins} Coins"
                val updatedMap = synced.missions + (missionId to prog.copy(claimed = true))
                synced.copy(
                    coins = CoinManager.credit(synced.coins, def.rewardCoins),
                    missions = updatedMap,
                )
            }
        }
    }

    fun claimAchievementReward(achievementId: String) {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val def = AchievementManager.definitions.firstOrNull { it.id == achievementId }
                    ?: return@updateProgress current
                val evaluated = AchievementManager.evaluateUnlocks(current)
                if (achievementId !in evaluated || achievementId in current.claimedAchievements) {
                    return@updateProgress current
                }
                soundManager.playVictory()
                _toastMessage.value = "${def.title} claimed! +${def.rewardCoins} Coins"
                current.copy(
                    coins = CoinManager.credit(current.coins, def.rewardCoins),
                    unlockedAchievements = evaluated,
                    claimedAchievements = current.claimedAchievements + achievementId,
                )
            }
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch {
            settingsRepo.updateSettings(transform)
        }
    }

    fun setGraphicsQuality(q: GraphicsQuality) = updateSettings { it.copy(graphicsQuality = q) }

    fun resetProgress() {
        soundManager.playClick()
        viewModelScope.launch {
            dataStore.resetAllProgress()
            _toastMessage.value = "Progress reset"
        }
    }

    fun shareScore(context: Context, levelNumber: Int, score: Int, stars: Int, timeSec: Float) {
        val level = LevelManager.getLevel(levelNumber)
        val bike = MotorcycleCatalog.byId(progress.value.selectedBikeId)
        val starIcons = "*".repeat(stars.coerceIn(1, 3))
        val text = "I just crushed Level $levelNumber (${level.title}) in MotoRush on my ${bike.name}! " +
            "[$starIcons] Score: $score | Time: ${"%.2f".format(timeSec)}s. Can you beat my time?"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MotoRush Challenge!")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Share MotoRush Score")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun shareProfileChallenge(context: Context) {
        val p = progress.value
        val text = "MotoRush Stats: ${p.totalStars()}/90 Stars | High Score: ${p.highestScore} | " +
            "${p.totalStunts} Stunts landed! Download MotoRush and try to beat my record!"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MotoRush Challenge")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Challenge a Friend")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
