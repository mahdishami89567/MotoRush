package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.entities.BikeCustomization
import com.example.entities.BikeUpgrades
import com.example.entities.BodySkinStyle
import com.example.entities.MotorcycleCatalog
import com.example.entities.SpeedEffectStyle
import com.example.entities.TireTrailStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.motoRushDataStore: DataStore<Preferences> by preferencesDataStore(name = "motorush_progress_v2")

class PlayerDataStore(private val context: Context) {
    private val progressKey = stringPreferencesKey("player_progress_json")

    val progressFlow: Flow<PlayerProgress> = context.motoRushDataStore.data.map { prefs ->
        val raw = prefs[progressKey]
        if (raw.isNullOrBlank()) PlayerProgress() else decodeProgress(raw)
    }

    suspend fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
        context.motoRushDataStore.edit { prefs ->
            val current = prefs[progressKey]?.let { decodeProgress(it) } ?: PlayerProgress()
            val updated = transform(current)
            prefs[progressKey] = encodeProgress(updated)
        }
    }

    // Restore a wallet only on a fresh installation. Later snapshots merge achievements,
    // not spent balances. The marker and progress are written in one transaction.
    suspend fun restoreBackup(backup:PlayerProgress) {
        val restoredKey=stringPreferencesKey("wallet_restored")
        context.motoRushDataStore.edit { prefs ->
            val current=prefs[progressKey]?.let { decodeProgress(it) } ?: PlayerProgress()
            val fresh=prefs[restoredKey]==null && current.coins==250 && current.totalDistanceMeters==0f &&
                current.totalLevelsCompleted==0 && current.unlockedBikeIds==MotorcycleCatalog.starterIds &&
                prefs.asMap().keys.none { it.name.startsWith("delivery_") }
            prefs[progressKey]=encodeProgress(current.mergeBackup(backup,fresh))
            prefs[restoredKey]="done"
        }
    }

    // Persist delivery and the receipt marker atomically, even across a process restart.
    suspend fun deliverOnce(receipt:String, amount:Int): Boolean {
        require(receipt.isNotBlank() && amount in setOf(500,2000,6500))
        val entry=stringPreferencesKey("delivery_"+receipt)
        var fresh=false
        context.motoRushDataStore.edit { prefs ->
            if (prefs[entry]==null) {
                val current=prefs[progressKey]?.let { decodeProgress(it) } ?: PlayerProgress()
                prefs[progressKey]=encodeProgress(current.copy(coins=Math.addExact(current.coins,amount)))
                prefs[entry]="done"
                fresh=true
            }
        }
        return fresh
    }

    suspend fun resetAllProgress() {
        context.motoRushDataStore.edit { prefs ->
            val current = prefs[progressKey]?.let { decodeProgress(it) } ?: PlayerProgress()
            prefs[progressKey] = encodeProgress(current.copy(highestUnlockedLevel=1,levelRecords=emptyMap(),tutorialCompleted=false))
        }
    }

    companion object {
        fun encodeProgress(p: PlayerProgress): String {
            val root = JSONObject()
            root.put("riderName",p.riderName)
            root.put("avatar",p.avatar)
            root.put("wheelDay",p.wheelDay)
            root.put("chestCount",p.chestCount)
            root.put("weekly",p.weekly)
            root.put("coins", p.coins.coerceAtLeast(0))
            root.put("selectedBikeId", p.selectedBikeId)
            root.put("unlockedBikeIds", JSONArray(p.unlockedBikeIds.toList()))

            val upgradesObj = JSONObject()
            for ((bikeId, up) in p.bikeUpgrades) {
                upgradesObj.put(
                    bikeId,
                    JSONObject().apply {
                        put("engine", up.engine)
                        put("acceleration", up.acceleration)
                        put("brakes", up.brakes)
                        put("suspension", up.suspension)
                        put("airControl", up.airControl)
                    }
                )
            }
            root.put("bikeUpgrades", upgradesObj)

            val customObj = JSONObject()
            for ((bikeId, c) in p.bikeCustomizations) {
                customObj.put(
                    bikeId,
                    JSONObject().apply {
                        if (c.bodyColor != null) put("bodyColor", c.bodyColor)
                        put("skinId", c.skinId)
                        put("rimColorId", c.rimColorId)
                        put("outfitId", c.outfitId)
                        put("helmetId", c.helmetId)
                        put("tireTrailId", c.tireTrailId)
                        put("speedEffectId", c.speedEffectId)
                    }
                )
            }
            root.put("bikeCustomizations", customObj)
            root.put("unlockedCustomItems", JSONArray(p.unlockedCustomItems.toList()))

            root.put("highestUnlockedLevel", p.highestUnlockedLevel)
            val recordsObj = JSONObject()
            for ((lvl, rec) in p.levelRecords) {
                recordsObj.put(
                    lvl.toString(),
                    JSONObject().apply {
                        put("levelNumber", rec.levelNumber)
                        put("completed", rec.completed)
                        put("stars", rec.stars)
                        put("bestTimeSec", rec.bestTimeSec.toDouble())
                        put("bestScore", rec.bestScore)
                    }
                )
            }
            root.put("levelRecords", recordsObj)

            root.put("unlockedAchievements", JSONArray(p.unlockedAchievements.toList()))
            root.put("claimedAchievements", JSONArray(p.claimedAchievements.toList()))
            root.put("totalDistanceMeters", p.totalDistanceMeters.toDouble())
            root.put("totalLevelsCompleted", p.totalLevelsCompleted)
            root.put("totalCoinsCollected", p.totalCoinsCollected)
            root.put("totalStunts", p.totalStunts)
            root.put("totalBackflips", p.totalBackflips)
            root.put("totalFrontflips", p.totalFrontflips)
            root.put("totalPerfectLandings", p.totalPerfectLandings)
            root.put("totalCrashes", p.totalCrashes)
            root.put("highestScore", p.highestScore)
            root.put("totalScoreAccumulated", p.totalScoreAccumulated)
            root.put("tutorialCompleted", p.tutorialCompleted)
            root.put("lastDailyRewardEpochDay", p.lastDailyRewardEpochDay)
            root.put("dailyStreak", p.dailyStreak)
            root.put("missionEpochDay", p.missionEpochDay)

            val missionsObj = JSONObject()
            for ((id, m) in p.missions) {
                missionsObj.put(
                    id,
                    JSONObject().apply {
                        put("id", m.id)
                        put("progress", m.progress)
                        put("claimed", m.claimed)
                    }
                )
            }
            root.put("missions", missionsObj)

            root.put(
                "settings",
                JSONObject().apply {
                    put("musicEnabled", p.settings.musicEnabled)
                    put("sfxEnabled", p.settings.sfxEnabled)
                    put("vibrationEnabled", p.settings.vibrationEnabled)
                    put("graphicsQuality", p.settings.graphicsQuality.level)
                    put("controlSensitivity", p.settings.controlSensitivity.toDouble())
                    put("controlSize",p.settings.controlSize.toDouble())
                    put("languageCode", p.settings.languageCode)
                }
            )
            return root.toString()
        }

        fun decodeProgress(raw: String): PlayerProgress {
            return try {
                val root = JSONObject(raw)
                val unlockedBikes = mutableSetOf<String>()
                val bikesArr = root.optJSONArray("unlockedBikeIds")
                if (bikesArr != null) {
                    for (i in 0 until bikesArr.length()) unlockedBikes.add(bikesArr.getString(i))
                }
                val validIds = MotorcycleCatalog.bikes.map { it.id }.toSet()
                unlockedBikes.retainAll(validIds)
                unlockedBikes.addAll(MotorcycleCatalog.starterIds)

                val selectedRaw = root.optString("selectedBikeId", MotorcycleCatalog.bikes.first().id)
                val selectedBike = if (selectedRaw in unlockedBikes) selectedRaw else MotorcycleCatalog.bikes.first().id

                val upgrades = mutableMapOf<String, BikeUpgrades>()
                val upObj = root.optJSONObject("bikeUpgrades")
                if (upObj != null) {
                    val keys = upObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val o = upObj.getJSONObject(k)
                        upgrades[k] = BikeUpgrades(
                            engine = o.optInt("engine", 0).coerceIn(0,BikeUpgrades.MAX_UPGRADE_LEVEL),
                            acceleration = o.optInt("acceleration", 0).coerceIn(0,BikeUpgrades.MAX_UPGRADE_LEVEL),
                            brakes = o.optInt("brakes", 0).coerceIn(0,BikeUpgrades.MAX_UPGRADE_LEVEL),
                            suspension = o.optInt("suspension", 0).coerceIn(0,BikeUpgrades.MAX_UPGRADE_LEVEL),
                            airControl = o.optInt("airControl", 0).coerceIn(0,BikeUpgrades.MAX_UPGRADE_LEVEL),
                        )
                    }
                }

                val customizations = mutableMapOf<String, BikeCustomization>()
                val custObj = root.optJSONObject("bikeCustomizations")
                if (custObj != null) {
                    val keys = custObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val o = custObj.getJSONObject(k)
                        customizations[k] = BikeCustomization(
                            bodyColor = if (o.has("bodyColor")) o.getInt("bodyColor") else null,
                            skinId = o.optString("skinId", BodySkinStyle.FACTORY.id),
                            rimColorId = o.optString("rimColorId", "rim_silver"),
                            outfitId = o.optString("outfitId", "outfit_apex"),
                            helmetId = o.optString("helmetId", "helmet_arctic"),
                            tireTrailId = o.optString("tireTrailId", TireTrailStyle.DUST.id),
                            speedEffectId = o.optString("speedEffectId", SpeedEffectStyle.WIND_STREAKS.id),
                        )
                    }
                }

                val unlockedItems = PlayerProgress.defaultUnlockedCustomItems().toMutableSet()
                root.optJSONArray("unlockedCustomItems")?.let { arr ->
                    for (i in 0 until arr.length()) unlockedItems.add(arr.getString(i))
                }

                val records = mutableMapOf<Int, LevelRecord>()
                val recObj = root.optJSONObject("levelRecords")
                if (recObj != null) {
                    val keys = recObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val o = recObj.getJSONObject(k)
                        val lvl = o.optInt("levelNumber", k.toIntOrNull() ?: 1)
                        records[lvl] = LevelRecord(
                            levelNumber = lvl,
                            completed = o.optBoolean("completed", false),
                            stars = o.optInt("stars", 0),
                            bestTimeSec = o.optDouble("bestTimeSec", 0.0).toFloat(),
                            bestScore = o.optInt("bestScore", 0),
                        )
                    }
                }

                val unlockedAch = mutableSetOf<String>()
                root.optJSONArray("unlockedAchievements")?.let { arr ->
                    for (i in 0 until arr.length()) unlockedAch.add(arr.getString(i))
                }
                val claimedAch = mutableSetOf<String>()
                root.optJSONArray("claimedAchievements")?.let { arr ->
                    for (i in 0 until arr.length()) claimedAch.add(arr.getString(i))
                }

                val missions = mutableMapOf<String, MissionProgress>()
                val misObj = root.optJSONObject("missions")
                if (misObj != null) {
                    val keys = misObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val o = misObj.getJSONObject(k)
                        missions[k] = MissionProgress(
                            id = o.optString("id", k),
                            progress = o.optInt("progress", 0),
                            claimed = o.optBoolean("claimed", false),
                        )
                    }
                }

                val sObj = root.optJSONObject("settings")
                val qualityLvl = sObj?.optInt("graphicsQuality", 2) ?: 2
                val quality = GraphicsQuality.entries.firstOrNull { it.level == qualityLvl } ?: GraphicsQuality.HIGH
                val settings = GameSettings(
                    musicEnabled = sObj?.optBoolean("musicEnabled", true) ?: true,
                    sfxEnabled = sObj?.optBoolean("sfxEnabled", true) ?: true,
                    vibrationEnabled = sObj?.optBoolean("vibrationEnabled", true) ?: true,
                    graphicsQuality = quality,
                    controlSensitivity = (sObj?.optDouble("controlSensitivity", 1.0) ?: 1.0).toFloat().coerceIn(0.6f, 1.5f),
                    languageCode = "fa",
                    controlSize=(sObj?.optDouble("controlSize",1.0) ?: 1.0).toFloat().coerceIn(0.85f,1.2f),
                )

                PlayerProgress(
                    riderName = root.optString("riderName","موتورسوار").take(18),
                    avatar = root.optInt("avatar",0).coerceIn(0,4),
                    wheelDay = root.optLong("wheelDay",-1L),
                    chestCount = root.optInt("chestCount",0),
                    weekly = root.optLong("weekly",-1L),
                    coins = root.optInt("coins", 250).coerceIn(0,10000000),
                    selectedBikeId = selectedBike,
                    unlockedBikeIds = unlockedBikes,
                    bikeUpgrades = upgrades,
                    bikeCustomizations = customizations,
                    unlockedCustomItems = unlockedItems,
                    highestUnlockedLevel = root.optInt("highestUnlockedLevel", 1).coerceIn(1, com.example.levels.LevelManager.totalLevels),
                    levelRecords = records,
                    unlockedAchievements = unlockedAch,
                    claimedAchievements = claimedAch,
                    totalDistanceMeters = root.optDouble("totalDistanceMeters", 0.0).toFloat(),
                    totalLevelsCompleted = root.optInt("totalLevelsCompleted", 0),
                    totalCoinsCollected = root.optInt("totalCoinsCollected", 0),
                    totalStunts = root.optInt("totalStunts", 0),
                    totalBackflips = root.optInt("totalBackflips", 0),
                    totalFrontflips = root.optInt("totalFrontflips", 0),
                    totalPerfectLandings = root.optInt("totalPerfectLandings", 0),
                    totalCrashes = root.optInt("totalCrashes", 0),
                    highestScore = root.optInt("highestScore", 0),
                    totalScoreAccumulated = root.optLong("totalScoreAccumulated", 0L),
                    tutorialCompleted = root.optBoolean("tutorialCompleted", false),
                    lastDailyRewardEpochDay = root.optLong("lastDailyRewardEpochDay", -1L),
                    dailyStreak = root.optInt("dailyStreak", 0),
                    missionEpochDay = root.optLong("missionEpochDay", -1L),
                    missions = missions,
                    settings = settings,
                )
            } catch (_: Throwable) {
                PlayerProgress()
            }
        }
    }
}
