package com.example.entities

enum class BikeStyle {
    DIRT_BIKE,
    TRIAL,
    SPORT_MX,
    CHOPPER_STUNT,
    ENDURO,
    CYBER_RACER,
    MONSTER_CROSS,
    APEX_PRO
}

enum class UpgradeCategory(val displayName: String, val shortLabel: String) {
    ENGINE("Engine", "Top Speed"),
    ACCELERATION("Acceleration", "Launch"),
    BRAKES("Brakes", "Stopping"),
    SUSPENSION("Suspension", "Landing"),
    AIR_CONTROL("Air Control", "Flip Speed")
}

data class BikeUpgrades(
    val engine: Int = 0,
    val acceleration: Int = 0,
    val brakes: Int = 0,
    val suspension: Int = 0,
    val airControl: Int = 0,
) {
    fun levelOf(category: UpgradeCategory): Int = when (category) {
        UpgradeCategory.ENGINE -> engine
        UpgradeCategory.ACCELERATION -> acceleration
        UpgradeCategory.BRAKES -> brakes
        UpgradeCategory.SUSPENSION -> suspension
        UpgradeCategory.AIR_CONTROL -> airControl
    }

    fun withUpgraded(category: UpgradeCategory): BikeUpgrades = when (category) {
        UpgradeCategory.ENGINE -> copy(engine = (engine + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
        UpgradeCategory.ACCELERATION -> copy(acceleration = (acceleration + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
        UpgradeCategory.BRAKES -> copy(brakes = (brakes + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
        UpgradeCategory.SUSPENSION -> copy(suspension = (suspension + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
        UpgradeCategory.AIR_CONTROL -> copy(airControl = (airControl + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
    }

    companion object {
        const val MAX_UPGRADE_LEVEL = 5
    }
}

data class EffectiveBikeStats(
    val maxSpeedMps: Float,
    val accelerationMps2: Float,
    val brakeDecelMps2: Float,
    val handlingGrip: Float,
    val stabilityFactor: Float,
    val suspensionDamping: Float,
    val airTorqueRadPerSec2: Float,
    val maxAirSpinSpeed: Float,
)

data class MotorcycleSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val price: Int,
    val style: BikeStyle,
    val defaultPrimaryColor: Int,
    val defaultAccentColor: Int,
    // Normalized ratings 1..100 for UI comparison
    val baseMaxSpeed: Int,
    val baseAcceleration: Int,
    val baseHandling: Int,
    val baseStability: Int,
    val baseAirControl: Int,
    val wheelRadiusM: Float = 0.36f,
    val wheelBaseM: Float = 1.64f,
) {
    fun computeEffectiveStats(upgrades: BikeUpgrades): EffectiveBikeStats {
        val speedRating = (baseMaxSpeed + upgrades.engine * 4).coerceAtMost(115)
        val accelRating = (baseAcceleration + upgrades.acceleration * 4).coerceAtMost(115)
        val brakeRating = (baseHandling + upgrades.brakes * 5).coerceAtMost(115)
        val stabRating = (baseStability + upgrades.suspension * 5).coerceAtMost(115)
        val airRating = (baseAirControl + upgrades.airControl * 5).coerceAtMost(115)

        return EffectiveBikeStats(
            maxSpeedMps = 17.5f + speedRating * 0.145f,
            accelerationMps2 = 12.5f + accelRating * 0.16f,
            brakeDecelMps2 = 16.0f + brakeRating * 0.17f,
            handlingGrip = 0.85f + brakeRating * 0.003f,
            stabilityFactor = 0.65f + stabRating * 0.004f,
            suspensionDamping = 0.72f + upgrades.suspension * 0.055f,
            airTorqueRadPerSec2 = 10.5f + airRating * 0.11f,
            maxAirSpinSpeed = 5.6f + airRating * 0.042f,
        )
    }

    fun upgradeCost(category: UpgradeCategory, currentLevel: Int): Int {
        val base = 90 + (price / 12)
        val catOffset = when (category) {
            UpgradeCategory.ENGINE -> 30
            UpgradeCategory.ACCELERATION -> 20
            UpgradeCategory.BRAKES -> 10
            UpgradeCategory.SUSPENSION -> 15
            UpgradeCategory.AIR_CONTROL -> 25
        }
        return (base + catOffset) * (currentLevel + 1)
    }
}

object MotorcycleCatalog {
    val customPaintColors: List<Int> = listOf(
        0xFFFF6B1A.toInt(), // Turbo Orange
        0xFF00E5FF.toInt(), // Cyber Cyan
        0xFFFFD13B.toInt(), // Trophy Gold
        0xFF22C55E.toInt(), // Venom Green
        0xFFEF4444.toInt(), // Crimson Red
        0xFFA855F7.toInt(), // Electric Violet
        0xFFF8FAFC.toInt(), // Arctic White
        0xFFEC4899.toInt(), // Hyper Pink
    )

    val bikes: List<MotorcycleSpec> = listOf(
        MotorcycleSpec(
            id = "trail_spark",
            name = "Trail Spark 125",
            tagline = "Agile starter dirt bike built for crisp control.",
            price = 0,
            style = BikeStyle.DIRT_BIKE,
            defaultPrimaryColor = 0xFFFF6B1A.toInt(),
            defaultAccentColor = 0xFF00E5FF.toInt(),
            baseMaxSpeed = 56,
            baseAcceleration = 60,
            baseHandling = 68,
            baseStability = 66,
            baseAirControl = 62,
        ),
        MotorcycleSpec(
            id = "dune_viper",
            name = "Dune Viper 250",
            tagline = "Long-travel desert forks soak up big landings.",
            price = 350,
            style = BikeStyle.ENDURO,
            defaultPrimaryColor = 0xFFFFD13B.toInt(),
            defaultAccentColor = 0xFFFF6B1A.toInt(),
            baseMaxSpeed = 64,
            baseAcceleration = 65,
            baseHandling = 70,
            baseStability = 74,
            baseAirControl = 66,
        ),
        MotorcycleSpec(
            id = "air_trial_x",
            name = "AirTrial Zero",
            tagline = "Featherweight stunt frame for rapid double flips.",
            price = 750,
            style = BikeStyle.TRIAL,
            defaultPrimaryColor = 0xFF00E5FF.toInt(),
            defaultAccentColor = 0xFFF8FAFC.toInt(),
            baseMaxSpeed = 66,
            baseAcceleration = 72,
            baseHandling = 82,
            baseStability = 70,
            baseAirControl = 86,
            wheelRadiusM = 0.34f,
            wheelBaseM = 1.56f,
        ),
        MotorcycleSpec(
            id = "blaze_mx",
            name = "Blaze MX 450",
            tagline = "Championship motocross power with snappy launch.",
            price = 1250,
            style = BikeStyle.SPORT_MX,
            defaultPrimaryColor = 0xFFEF4444.toInt(),
            defaultAccentColor = 0xFFFFD13B.toInt(),
            baseMaxSpeed = 76,
            baseAcceleration = 78,
            baseHandling = 75,
            baseStability = 76,
            baseAirControl = 74,
        ),
        MotorcycleSpec(
            id = "iron_bandit",
            name = "Iron Bandit",
            tagline = "Heavy-torque stunt cruiser that crushes steep climbs.",
            price = 1850,
            style = BikeStyle.CHOPPER_STUNT,
            defaultPrimaryColor = 0xFFA855F7.toInt(),
            defaultAccentColor = 0xFF00E5FF.toInt(),
            baseMaxSpeed = 80,
            baseAcceleration = 74,
            baseHandling = 72,
            baseStability = 88,
            baseAirControl = 70,
            wheelBaseM = 1.78f,
        ),
        MotorcycleSpec(
            id = "titan_cross",
            name = "Titan Cross",
            tagline = "Oversized suspension monster built for mega gaps.",
            price = 2600,
            style = BikeStyle.MONSTER_CROSS,
            defaultPrimaryColor = 0xFF22C55E.toInt(),
            defaultAccentColor = 0xFFFFD13B.toInt(),
            baseMaxSpeed = 84,
            baseAcceleration = 82,
            baseHandling = 78,
            baseStability = 90,
            baseAirControl = 78,
            wheelRadiusM = 0.39f,
            wheelBaseM = 1.72f,
        ),
        MotorcycleSpec(
            id = "neon_phantom",
            name = "Neon Phantom",
            tagline = "Sleek futuristic turbine racer with razor air balance.",
            price = 3600,
            style = BikeStyle.CYBER_RACER,
            defaultPrimaryColor = 0xFF00E5FF.toInt(),
            defaultAccentColor = 0xFFEC4899.toInt(),
            baseMaxSpeed = 91,
            baseAcceleration = 88,
            baseHandling = 86,
            baseStability = 84,
            baseAirControl = 90,
        ),
        MotorcycleSpec(
            id = "apex_valkyrie",
            name = "Apex Valkyrie",
            tagline = "Ultimate pro-series hyper-bike. Unmatched velocity & flips.",
            price = 5200,
            style = BikeStyle.APEX_PRO,
            defaultPrimaryColor = 0xFFFFD13B.toInt(),
            defaultAccentColor = 0xFF00E5FF.toInt(),
            baseMaxSpeed = 97,
            baseAcceleration = 95,
            baseHandling = 92,
            baseStability = 92,
            baseAirControl = 95,
        ),
    )

    fun byId(id: String): MotorcycleSpec = bikes.firstOrNull { it.id == id } ?: bikes.first()
}
