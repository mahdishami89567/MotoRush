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
import com.example.entities.BikeCustomization
import com.example.entities.BikeUpgrades
import com.example.entities.BodySkinStyle
import com.example.entities.CustomizationCatalog
import com.example.entities.MotorcycleCatalog
import com.example.entities.SpeedEffectStyle
import com.example.entities.TireTrailStyle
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
        onTutorialCompleted = { markTutorialCompleted() },
    )

    val club = Club(application,viewModelScope,dataStore,gameEngine)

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
                gameEngine.controlSize = p.settings.controlSize
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun updateRider(name:String, avatar:Int) {
        viewModelScope.launch { dataStore.updateProgress { it.copy(riderName=name.trim().take(18).ifEmpty { "موتورسوار" },avatar=avatar) } }
    }

    fun bonus(wheel:Boolean, index:Int) {
        viewModelScope.launch {
            dataStore.updateProgress { p ->
                val day = RewardManager.currentEpochDay()
                if (wheel && day <= p.wheelDay || !wheel && p.totalLevelsCompleted/3 <= p.chestCount)
                    return@updateProgress p
                val gift = if (wheel) prizes[index.coerceIn(prizes.indices)] else 120
                _toastMessage.value = "$gift سکه گرفتی!"
                p.copy(coins=CoinManager.credit(p.coins,gift), wheelDay=if(wheel) day else p.wheelDay,
                    chestCount=p.chestCount + if(wheel) 0 else 1)
            }
        }
    }

    private var trialBikeId:String?=null
    fun startPractice(bikeId:String) {
        startLevel(1,mode=com.example.game.Ride.PRACTICE,trialId=bikeId)
    }

    fun startLevel(levelNumber: Int, forceTutorial: Boolean = false, mode: com.example.game.Ride = com.example.game.Ride.STORY,trialId:String?=null) {
        gameEngine.ride = mode
        val p = progress.value
        val clampedLevel = levelNumber.coerceIn(1, LevelManager.totalLevels)
        _activeLevelNumber.value = clampedLevel
        trialBikeId=if(mode==com.example.game.Ride.PRACTICE) trialId ?: p.selectedBikeId else null
        val bikeSpec = MotorcycleCatalog.byId(trialBikeId ?: p.selectedBikeId)
        val upgrades = p.bikeUpgrades[bikeSpec.id] ?: BikeUpgrades()
        val customization = p.customizationFor(bikeSpec.id)
        val showTutorial = mode!=com.example.game.Ride.PRACTICE && (forceTutorial || (clampedLevel == 1 && !p.tutorialCompleted))
        gameEngine.loadLevel(
            levelNumber = clampedLevel,
            bikeSpec = bikeSpec,
            upgrades = upgrades,
            customization = customization,
            showInteractiveTutorial = showTutorial,
        )
    }

    fun restartCurrentLevel() {
        startLevel(_activeLevelNumber.value, mode=gameEngine.ride,trialId=trialBikeId)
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

    private fun markTutorialCompleted() {
        viewModelScope.launch {
            dataStore.updateProgress { it.copy(tutorialCompleted = true) }
        }
    }

    private fun handleLevelCompleted(result: GameEngine.LevelFinishResult) {
        val mode = gameEngine.ride
        if(mode==com.example.game.Ride.PRACTICE)return
        if(mode == com.example.game.Ride.CUP) club.submit(progress.value,result.score)
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val earnedTotal = result.baseLevelCoins + result.coinsCollected + result.stuntBonusCoins
                if (mode != com.example.game.Ride.STORY) {
                    return@updateProgress current.copy(
                        coins=CoinManager.credit(current.coins,earnedTotal),
                        totalDistanceMeters=current.totalDistanceMeters + result.distanceMeters,
                        highestScore=maxOf(current.highestScore,result.score),
                        totalLevelsCompleted=current.totalLevelsCompleted + 1,
                        totalScoreAccumulated=current.totalScoreAccumulated + result.score)
                }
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
                    totalScoreAccumulated = current.totalScoreAccumulated + result.score,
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
        if(gameEngine.ride==com.example.game.Ride.PRACTICE)return
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                var next = current.copy(
                    coins = CoinManager.credit(current.coins, result.coinsCollected),
                    totalDistanceMeters = current.totalDistanceMeters + result.distanceMeters,
                    totalCoinsCollected = current.totalCoinsCollected + (result.coinsCollected / 5).coerceAtLeast(0),
                    totalCrashes = current.totalCrashes + 1,
                    highestScore = maxOf(current.highestScore, result.score),
                    totalScoreAccumulated = current.totalScoreAccumulated + result.score,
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

    fun selectOrBuyBike(bikeId: String, onSuccess: () -> Unit = {}) {
        val spec = MotorcycleCatalog.byId(bikeId)
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                if (bikeId in current.unlockedBikeIds) {
                    soundManager.playClick()
                    onSuccess()
                    current.copy(selectedBikeId = bikeId)
                } else {
                    val newBalance = CoinManager.spend(current.coins, spec.price)
                    if (newBalance == null) {
                        _toastMessage.value = "${spec.price - current.coins} سکه کم داری!"
                        current
                    } else {
                        soundManager.playVictory()
                        _toastMessage.value = "${spec.name} باز شد!"
                        onSuccess()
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

    fun upgradeBike(bikeId: String, category: UpgradeCategory, onSuccess: () -> Unit = {}) {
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
                    _toastMessage.value = "${cost - current.coins} سکه کم داری!"
                    current
                } else {
                    soundManager.playCoin()
                    onSuccess()
                    current.copy(
                        coins = newBalance,
                        bikeUpgrades = current.bikeUpgrades + (bikeId to curUp.withUpgraded(category)),
                    )
                }
            }
        }
    }

    private fun purchaseOrApplyCustomItem(
        bikeId: String,
        unlockKey: String,
        price: Int,
        itemLabel: String,
        applyCustomization: (BikeCustomization) -> BikeCustomization,
    ) {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val alreadyOwned = price == 0 || unlockKey in current.unlockedCustomItems
                val newBalance = if (alreadyOwned) current.coins else CoinManager.spend(current.coins, price)
                if (newBalance == null) {
                    _toastMessage.value = "برای $itemLabel به ${price - current.coins} سکهٔ دیگر نیاز داری!"
                    current
                } else {
                    if (!alreadyOwned) {
                        soundManager.playStunt()
                        _toastMessage.value = "$itemLabel باز شد!"
                    } else {
                        soundManager.playClick()
                    }
                    val updatedCust = applyCustomization(current.customizationFor(bikeId))
                    current.copy(
                        coins = newBalance,
                        unlockedCustomItems = current.unlockedCustomItems + unlockKey,
                        bikeCustomizations = current.bikeCustomizations + (bikeId to updatedCust),
                    )
                }
            }
        }
    }

    fun selectOrUnlockBodyColor(bikeId: String, itemId: String) {
        val item = CustomizationCatalog.bodyColors.firstOrNull { it.id == itemId } ?: return
        purchaseOrApplyCustomItem(bikeId, item.id, item.price, item.name) {
            it.copy(bodyColor = item.colorInt)
        }
    }

    fun selectOrUnlockSkin(bikeId: String, skin: BodySkinStyle) {
        purchaseOrApplyCustomItem(bikeId, "skin_${skin.id}", skin.price, skin.displayName) {
            it.copy(skinId = skin.id)
        }
    }

    fun selectOrUnlockRimColor(bikeId: String, itemId: String) {
        val item = CustomizationCatalog.rimById(itemId)
        purchaseOrApplyCustomItem(bikeId, item.id, item.price, item.name) {
            it.copy(rimColorId = item.id)
        }
    }

    fun selectOrUnlockOutfit(bikeId: String, itemId: String) {
        val item = CustomizationCatalog.outfitById(itemId)
        purchaseOrApplyCustomItem(bikeId, item.id, item.price, item.name) {
            it.copy(outfitId = item.id)
        }
    }

    fun selectOrUnlockHelmet(bikeId: String, itemId: String) {
        val item = CustomizationCatalog.helmetById(itemId)
        purchaseOrApplyCustomItem(bikeId, item.id, item.price, item.name) {
            it.copy(helmetId = item.id)
        }
    }

    fun selectOrUnlockTireTrail(bikeId: String, trail: TireTrailStyle) {
        purchaseOrApplyCustomItem(bikeId, "trail_${trail.id}", trail.price, trail.displayName) {
            it.copy(tireTrailId = trail.id)
        }
    }

    fun selectOrUnlockSpeedEffect(bikeId: String, fx: SpeedEffectStyle) {
        purchaseOrApplyCustomItem(bikeId, "speed_${fx.id}", fx.price, fx.displayName) {
            it.copy(speedEffectId = fx.id)
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            dataStore.updateProgress { current ->
                val claimed = RewardManager.claimDailyReward(current)
                if (claimed == null) {
                    _toastMessage.value = "جایزهٔ امروز را قبلاً گرفتی!"
                    current
                } else {
                    soundManager.playVictory()
                    _toastMessage.value = "${claimed.second} سکه گرفتی!"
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
                _toastMessage.value = "مأموریت تمام شد! ${def.rewardCoins} سکه گرفتی"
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
                _toastMessage.value = "پاداش ${def.title} را گرفتی! ${def.rewardCoins} سکه"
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
            _toastMessage.value = "پیشرفت پاک شد"
        }
    }

    fun shareScore(context: Context, levelNumber: Int, score: Int, stars: Int, timeSec: Float) {
        val level = LevelManager.getLevel(levelNumber)
        val bike = MotorcycleCatalog.byId(progress.value.selectedBikeId)
        val starIcons = "*".repeat(stars.coerceIn(1, 3))
        val text = "مرحلهٔ $levelNumber (${level.title}) موتوراش رو با ${bike.name} رد کردم! " +
            "[$starIcons] امتیاز $score، زمان ${"%.2f".format(timeSec)} ثانیه. می‌تونی سریع‌تر باشی؟"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "چالش موتوراش!")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "اشتراک امتیاز موتوراش")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun shareProfileChallenge(context: Context) {
        val p = progress.value
        val text = "موتوراش، سطح ${p.playerLevel()} (${p.playerRankTitle()}) با ${p.totalStars()} از ${LevelManager.totalLevels * 3} ستاره. " +
            "رکوردم ${p.highestScore} امتیازه و ${p.unlockedBikeIds.size} موتور از ${MotorcycleCatalog.bikes.size} موتور دارم! می‌تونی رکوردم رو بزنی؟"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "چالش موتوراش")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "دوستت را دعوت کن")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
