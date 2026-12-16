package com.example.entities

enum class BikeStyle {
    SUPERBIKE_AERO,
    SUPERCHARGED_H2,
    HYPER_NAKED,
    ITALIAN_V4,
    HYPERSPORT_HAYABUSA,
    TRELLIS_BEAST,
    M_CARBON_GP,
    WSBK_RACE
}

enum class WheelSpokeStyle {
    FIVE_SPOKE,
    Y_SPOKE,
    TURBINE_BLADE,
    MULTI_SPOKE,
    CARBON_SPLIT
}

data class EngineSoundProfile(
    val idleHz: Float,
    val maxHz: Float,
    val harmonic2Gain: Float,
    val harmonic3Gain: Float,
    val superchargerWhine: Float = 0f,
)

enum class UpgradeCategory(val displayName: String, val shortLabel: String) {
    ENGINE("Engine Power", "Top Speed"),
    ACCELERATION("Acceleration", "Launch Torque"),
    BRAKES("Braking", "Stopping Power"),
    SUSPENSION("Stability", "Landing & Grip"),
    AIR_CONTROL("Air Control", "Flip Agility")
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
    val inspiredBy: String,
    val categoryBadge: String,
    val tagline: String,
    val price: Int,
    val style: BikeStyle,
    val spokeStyle: WheelSpokeStyle,
    val soundProfile: EngineSoundProfile,
    val defaultPrimaryColor: Int,
    val defaultAccentColor: Int,
    val forkColor: Int,
    val hasAeroWinglets: Boolean = false,
    val hasTrellisFrame: Boolean = false,
    val hasTwinExhaust: Boolean = false,
    // Normalized ratings 1..100 for UI comparison
    val baseMaxSpeed: Int,
    val baseAcceleration: Int,
    val baseHandling: Int,
    val baseStability: Int,
    val baseAirControl: Int,
    val wheelRadiusM: Float = 0.36f,
    val wheelBaseM: Float = 1.66f,
) {
    fun ratingWithUpgrades(category: UpgradeCategory, upgrades: BikeUpgrades): Int {
        return when (category) {
            UpgradeCategory.ENGINE -> (baseMaxSpeed + upgrades.engine * 4).coerceAtMost(120)
            UpgradeCategory.ACCELERATION -> (baseAcceleration + upgrades.acceleration * 4).coerceAtMost(120)
            UpgradeCategory.BRAKES -> (baseHandling + upgrades.brakes * 5).coerceAtMost(120)
            UpgradeCategory.SUSPENSION -> (baseStability + upgrades.suspension * 5).coerceAtMost(120)
            UpgradeCategory.AIR_CONTROL -> (baseAirControl + upgrades.airControl * 5).coerceAtMost(120)
        }
    }

    fun ratingGainPerUpgrade(category: UpgradeCategory): Int = when (category) {
        UpgradeCategory.ENGINE, UpgradeCategory.ACCELERATION -> 4
        UpgradeCategory.BRAKES, UpgradeCategory.SUSPENSION, UpgradeCategory.AIR_CONTROL -> 5
    }

    fun computeEffectiveStats(upgrades: BikeUpgrades): EffectiveBikeStats {
        val speedRating = ratingWithUpgrades(UpgradeCategory.ENGINE, upgrades)
        val accelRating = ratingWithUpgrades(UpgradeCategory.ACCELERATION, upgrades)
        val brakeRating = ratingWithUpgrades(UpgradeCategory.BRAKES, upgrades)
        val stabRating = ratingWithUpgrades(UpgradeCategory.SUSPENSION, upgrades)
        val airRating = ratingWithUpgrades(UpgradeCategory.AIR_CONTROL, upgrades)

        return EffectiveBikeStats(
            maxSpeedMps = 18.0f + speedRating * 0.148f,
            accelerationMps2 = 13.0f + accelRating * 0.165f,
            brakeDecelMps2 = 16.5f + brakeRating * 0.175f,
            handlingGrip = 0.86f + brakeRating * 0.003f,
            stabilityFactor = 0.68f + stabRating * 0.0042f,
            suspensionDamping = 0.74f + upgrades.suspension * 0.058f,
            airTorqueRadPerSec2 = 11.0f + airRating * 0.115f,
            maxAirSpinSpeed = 5.8f + airRating * 0.044f,
        )
    }

    fun upgradeCost(category: UpgradeCategory, currentLevel: Int): Int {
        val base = 95 + (price / 16)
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
    val customPaintColors: List<Int> = CustomizationCatalog.bodyColors.map { it.colorInt }

    val bikes: List<MotorcycleSpec> = listOf(
        MotorcycleSpec(
            id = "mt09_hyper",
            name = "MT-09 Hyper",
            inspiredBy = "Inspired by Yamaha MT-09",
            categoryBadge = "HYPER NAKED",
            tagline = "Lightweight triple-cylinder torque monster with snappy air flips.",
            price = 0,
            style = BikeStyle.HYPER_NAKED,
            spokeStyle = WheelSpokeStyle.FIVE_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 64f, maxHz = 195f, harmonic2Gain = 0.35f, harmonic3Gain = 0.18f),
            defaultPrimaryColor = 0xFF1E293B.toInt(),
            defaultAccentColor = 0xFF00E5FF.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            baseMaxSpeed = 62,
            baseAcceleration = 68,
            baseHandling = 74,
            baseStability = 68,
            baseAirControl = 76,
            wheelRadiusM = 0.35f,
            wheelBaseM = 1.60f,
        ),
        MotorcycleSpec(
            id = "zx10r_apex",
            name = "Ninja ZX-10R",
            inspiredBy = "Inspired by Kawasaki Ninja ZX-10R",
            categoryBadge = "WSBK SUPERBIKE",
            tagline = "Razor-sharp green track weapon with balanced race suspension.",
            price = 380,
            style = BikeStyle.WSBK_RACE,
            spokeStyle = WheelSpokeStyle.Y_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 68f, maxHz = 220f, harmonic2Gain = 0.32f, harmonic3Gain = 0.14f),
            defaultPrimaryColor = 0xFF22C55E.toInt(),
            defaultAccentColor = 0xFFF8FAFC.toInt(),
            forkColor = 0xFF94A3B8.toInt(),
            hasAeroWinglets = true,
            baseMaxSpeed = 72,
            baseAcceleration = 70,
            baseHandling = 76,
            baseStability = 74,
            baseAirControl = 74,
        ),
        MotorcycleSpec(
            id = "super_duke_1290",
            name = "Super Duke 1290 R",
            inspiredBy = "Inspired by KTM 1290 Super Duke R",
            categoryBadge = "THE BEAST",
            tagline = "Exposed orange trellis V-twin built for violent launch & wheelies.",
            price = 720,
            style = BikeStyle.TRELLIS_BEAST,
            spokeStyle = WheelSpokeStyle.FIVE_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 52f, maxHz = 172f, harmonic2Gain = 0.45f, harmonic3Gain = 0.25f),
            defaultPrimaryColor = 0xFFFF6B1A.toInt(),
            defaultAccentColor = 0xFF0F172A.toInt(),
            forkColor = 0xFFCBD5E1.toInt(),
            hasTrellisFrame = true,
            baseMaxSpeed = 75,
            baseAcceleration = 82,
            baseHandling = 78,
            baseStability = 76,
            baseAirControl = 80,
            wheelBaseM = 1.62f,
        ),
        MotorcycleSpec(
            id = "yzf_r1_cross",
            name = "YZF-R1 Crossplane",
            inspiredBy = "Inspired by Yamaha YZF-R1",
            categoryBadge = "CROSSPLANE 1000",
            tagline = "Iconic twin-eye race fairing with unmistakable crossplane growl.",
            price = 1100,
            style = BikeStyle.SUPERBIKE_AERO,
            spokeStyle = WheelSpokeStyle.MULTI_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 58f, maxHz = 205f, harmonic2Gain = 0.42f, harmonic3Gain = 0.20f),
            defaultPrimaryColor = 0xFF2563EB.toInt(),
            defaultAccentColor = 0xFFF8FAFC.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasAeroWinglets = true,
            baseMaxSpeed = 78,
            baseAcceleration = 76,
            baseHandling = 82,
            baseStability = 80,
            baseAirControl = 78,
        ),
        MotorcycleSpec(
            id = "streetfighter_v4",
            name = "Streetfighter V4",
            inspiredBy = "Inspired by Ducati Streetfighter V4",
            categoryBadge = "BIPLANE NAKED",
            tagline = "Aggressive biplane winglets and explosive mid-air rotation.",
            price = 1550,
            style = BikeStyle.TRELLIS_BEAST,
            spokeStyle = WheelSpokeStyle.Y_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 60f, maxHz = 212f, harmonic2Gain = 0.40f, harmonic3Gain = 0.22f),
            defaultPrimaryColor = 0xFFDC2626.toInt(),
            defaultAccentColor = 0xFF1E293B.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasAeroWinglets = true,
            hasTrellisFrame = true,
            hasTwinExhaust = true,
            baseMaxSpeed = 81,
            baseAcceleration = 83,
            baseHandling = 81,
            baseStability = 79,
            baseAirControl = 85,
        ),
        MotorcycleSpec(
            id = "rsv4_factory",
            name = "Aprilia RSV4",
            inspiredBy = "Inspired by Aprilia RSV4 Factory",
            categoryBadge = "V4 TRACK WEAPON",
            tagline = "Compact Italian V4 chassis crafted for surgical stunt landings.",
            price = 2050,
            style = BikeStyle.ITALIAN_V4,
            spokeStyle = WheelSpokeStyle.CARBON_SPLIT,
            soundProfile = EngineSoundProfile(idleHz = 62f, maxHz = 218f, harmonic2Gain = 0.38f, harmonic3Gain = 0.24f),
            defaultPrimaryColor = 0xFF0F172A.toInt(),
            defaultAccentColor = 0xFFEF4444.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasAeroWinglets = true,
            baseMaxSpeed = 83,
            baseAcceleration = 82,
            baseHandling = 86,
            baseStability = 84,
            baseAirControl = 84,
            wheelBaseM = 1.63f,
        ),
        MotorcycleSpec(
            id = "fireblade_rrr",
            name = "Fireblade RR-R",
            inspiredBy = "Inspired by Honda CBR1000RR-R",
            categoryBadge = "HRC AERO",
            tagline = "High-revving GP blade with tri-wing stability over mega gaps.",
            price = 2550,
            style = BikeStyle.SUPERBIKE_AERO,
            spokeStyle = WheelSpokeStyle.Y_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 72f, maxHz = 238f, harmonic2Gain = 0.30f, harmonic3Gain = 0.16f),
            defaultPrimaryColor = 0xFFEF4444.toInt(),
            defaultAccentColor = 0xFF2563EB.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasAeroWinglets = true,
            baseMaxSpeed = 86,
            baseAcceleration = 84,
            baseHandling = 85,
            baseStability = 86,
            baseAirControl = 82,
        ),
        MotorcycleSpec(
            id = "s1000rr_shift",
            name = "BMW S1000RR",
            inspiredBy = "Inspired by BMW S1000RR",
            categoryBadge = "SHIFTCAM PRO",
            tagline = "Precision German inline-four with razor braking & traction.",
            price = 3100,
            style = BikeStyle.WSBK_RACE,
            spokeStyle = WheelSpokeStyle.MULTI_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 70f, maxHz = 232f, harmonic2Gain = 0.31f, harmonic3Gain = 0.15f),
            defaultPrimaryColor = 0xFFF8FAFC.toInt(),
            defaultAccentColor = 0xFF2563EB.toInt(),
            forkColor = 0xFFCBD5E1.toInt(),
            hasAeroWinglets = true,
            baseMaxSpeed = 88,
            baseAcceleration = 86,
            baseHandling = 88,
            baseStability = 88,
            baseAirControl = 84,
        ),
        MotorcycleSpec(
            id = "panigale_v4",
            name = "Panigale V4",
            inspiredBy = "Inspired by Ducati Panigale V4",
            categoryBadge = "DESMOSEDICI",
            tagline = "Sculpted scarlet Italian icon with ferocious V4 acceleration.",
            price = 3700,
            style = BikeStyle.ITALIAN_V4,
            spokeStyle = WheelSpokeStyle.Y_SPOKE,
            soundProfile = EngineSoundProfile(idleHz = 61f, maxHz = 224f, harmonic2Gain = 0.42f, harmonic3Gain = 0.22f),
            defaultPrimaryColor = 0xFFDC2626.toInt(),
            defaultAccentColor = 0xFFF8FAFC.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasAeroWinglets = true,
            hasTwinExhaust = true,
            baseMaxSpeed = 91,
            baseAcceleration = 90,
            baseHandling = 87,
            baseStability = 87,
            baseAirControl = 87,
        ),
        MotorcycleSpec(
            id = "hayabusa_gsx",
            name = "Hayabusa 1300",
            inspiredBy = "Inspired by Suzuki Hayabusa",
            categoryBadge = "HYPERSPORT",
            tagline = "Ultimate straight-line falcon built to clear the widest chasms.",
            price = 4300,
            style = BikeStyle.HYPERSPORT_HAYABUSA,
            spokeStyle = WheelSpokeStyle.TURBINE_BLADE,
            soundProfile = EngineSoundProfile(idleHz = 56f, maxHz = 200f, harmonic2Gain = 0.36f, harmonic3Gain = 0.18f),
            defaultPrimaryColor = 0xFFCBD5E1.toInt(),
            defaultAccentColor = 0xFFFF6B1A.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasTwinExhaust = true,
            baseMaxSpeed = 96,
            baseAcceleration = 88,
            baseHandling = 82,
            baseStability = 94,
            baseAirControl = 78,
            wheelBaseM = 1.76f,
        ),
        MotorcycleSpec(
            id = "ninja_h2_super",
            name = "Ninja H2",
            inspiredBy = "Inspired by Kawasaki Ninja H2",
            categoryBadge = "SUPERCHARGED",
            tagline = "Forced-induction supercharger whine & mirror-chrome trellis fury.",
            price = 5000,
            style = BikeStyle.SUPERCHARGED_H2,
            spokeStyle = WheelSpokeStyle.TURBINE_BLADE,
            soundProfile = EngineSoundProfile(idleHz = 66f, maxHz = 242f, harmonic2Gain = 0.33f, harmonic3Gain = 0.20f, superchargerWhine = 0.32f),
            defaultPrimaryColor = 0xFF0F172A.toInt(),
            defaultAccentColor = 0xFF22C55E.toInt(),
            forkColor = 0xFF94A3B8.toInt(),
            hasAeroWinglets = true,
            hasTrellisFrame = true,
            baseMaxSpeed = 98,
            baseAcceleration = 94,
            baseHandling = 88,
            baseStability = 90,
            baseAirControl = 89,
        ),
        MotorcycleSpec(
            id = "m1000rr_carbon",
            name = "BMW M 1000 RR",
            inspiredBy = "Inspired by BMW M 1000 RR",
            categoryBadge = "M COMPETITION",
            tagline = "Full carbon-aero championship pinnacle. Unrivaled speed & flips.",
            price = 5800,
            style = BikeStyle.M_CARBON_GP,
            spokeStyle = WheelSpokeStyle.CARBON_SPLIT,
            soundProfile = EngineSoundProfile(idleHz = 74f, maxHz = 250f, harmonic2Gain = 0.34f, harmonic3Gain = 0.18f, superchargerWhine = 0.12f),
            defaultPrimaryColor = 0xFF0F172A.toInt(),
            defaultAccentColor = 0xFF00E5FF.toInt(),
            forkColor = 0xFFFFD13B.toInt(),
            hasAeroWinglets = true,
            baseMaxSpeed = 99,
            baseAcceleration = 96,
            baseHandling = 94,
            baseStability = 94,
            baseAirControl = 95,
        ),
    )

    fun byId(id: String): MotorcycleSpec = bikes.firstOrNull { it.id == id } ?: bikes.first()
}
