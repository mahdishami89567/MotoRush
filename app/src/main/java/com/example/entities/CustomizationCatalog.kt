package com.example.entities

enum class BodySkinStyle(val id: String, val displayName: String, val price: Int) {
    FACTORY("factory", "Factory Finish", 0),
    RACING_STRIPES("stripes", "GP Twin Stripes", 180),
    CARBON_WEAVE("carbon", "Carbon Aero", 320),
    CYBER_CAMO("cyber", "Cyber Circuit", 450),
    GOLD_APEX("gold_apex", "Championship Gold", 680),
}

enum class TireTrailStyle(val id: String, val displayName: String, val price: Int, val colorHex: Int) {
    DUST("dust", "Classic Dust", 0, 0xFFD6B37C.toInt()),
    NEON_CYAN("neon_cyan", "Cyber Cyan Streak", 220, 0xFF00E5FF.toInt()),
    BLAZE_FLAME("blaze_flame", "Blaze Ember Trail", 360, 0xFFFF6B1A.toInt()),
    GOLD_SPARKS("gold_sparks", "Gold Championship", 500, 0xFFFFD13B.toInt()),
    PLASMA_VIOLET("plasma", "Plasma Hyper Trail", 720, 0xFFA855F7.toInt()),
}

enum class SpeedEffectStyle(val id: String, val displayName: String, val price: Int, val colorHex: Int) {
    WIND_STREAKS("wind", "Aero Wind Lines", 0, 0xFFE2E8F0.toInt()),
    TURBO_BLUE("turbo_blue", "Nitro Blue Flame", 240, 0xFF00E5FF.toInt()),
    AFTERBURNER("afterburner", "Crimson Afterburner", 400, 0xFFEF4444.toInt()),
    LIGHTNING_ARC("lightning", "Voltage Arcs", 650, 0xFFFFD13B.toInt()),
}

data class SwatchItem(
    val id: String,
    val name: String,
    val colorInt: Int,
    val secondaryColorInt: Int = colorInt,
    val price: Int = 0,
)

data class BikeCustomization(
    val bodyColor: Int? = null,
    val skinId: String = BodySkinStyle.FACTORY.id,
    val rimColorId: String = "rim_silver",
    val outfitId: String = "outfit_apex",
    val helmetId: String = "helmet_arctic",
    val tireTrailId: String = TireTrailStyle.DUST.id,
    val speedEffectId: String = SpeedEffectStyle.WIND_STREAKS.id,
)

object CustomizationCatalog {
    val bodyColors: List<SwatchItem> = listOf(
        SwatchItem("col_lime", "Kawa Lime", 0xFF22C55E.toInt(), price = 0),
        SwatchItem("col_orange", "Turbo Orange", 0xFFFF6B1A.toInt(), price = 0),
        SwatchItem("col_blue", "Racing Blue", 0xFF2563EB.toInt(), price = 0),
        SwatchItem("col_crimson", "Corsa Red", 0xFFDC2626.toInt(), price = 0),
        SwatchItem("col_cyan", "Electric Cyan", 0xFF00E5FF.toInt(), price = 120),
        SwatchItem("col_pearl", "Arctic Pearl", 0xFFF8FAFC.toInt(), price = 140),
        SwatchItem("col_gold", "Solar Gold", 0xFFFFD13B.toInt(), price = 220),
        SwatchItem("col_violet", "Phantom Violet", 0xFFA855F7.toInt(), price = 260),
        SwatchItem("col_stealth", "Stealth Matte", 0xFF1E293B.toInt(), price = 300),
        SwatchItem("col_pink", "Hyper Magenta", 0xFFEC4899.toInt(), price = 320),
    )

    val rimColors: List<SwatchItem> = listOf(
        SwatchItem("rim_silver", "Alloy Silver", 0xFFCBD5E1.toInt(), price = 0),
        SwatchItem("rim_black", "Carbon Black", 0xFF334155.toInt(), price = 0),
        SwatchItem("rim_orange", "Beast Orange", 0xFFFF6B1A.toInt(), price = 110),
        SwatchItem("rim_cyan", "Neon Cyan", 0xFF00E5FF.toInt(), price = 140),
        SwatchItem("rim_gold", "Forged Gold", 0xFFFFD13B.toInt(), price = 180),
        SwatchItem("rim_crimson", "Track Crimson", 0xFFEF4444.toInt(), price = 180),
        SwatchItem("rim_lime", "Acid Lime", 0xFF4ADE80.toInt(), price = 200),
    )

    val riderOutfits: List<SwatchItem> = listOf(
        SwatchItem("outfit_apex", "Apex Slate", 0xFF334155.toInt(), 0xFFFF6B1A.toInt(), price = 0),
        SwatchItem("outfit_corsa", "Corsa Crimson", 0xFFDC2626.toInt(), 0xFFF8FAFC.toInt(), price = 150),
        SwatchItem("outfit_blue", "Factory Blue", 0xFF1D4ED8.toInt(), 0xFF00E5FF.toInt(), price = 150),
        SwatchItem("outfit_neon", "Neon Viper", 0xFF15803D.toInt(), 0xFF4ADE80.toInt(), price = 220),
        SwatchItem("outfit_stealth", "Shadow Carbon", 0xFF0F172A.toInt(), 0xFF00E5FF.toInt(), price = 280),
        SwatchItem("outfit_gold", "Champion Gold", 0xFFD97706.toInt(), 0xFFFFD13B.toInt(), price = 420),
    )

    val helmets: List<SwatchItem> = listOf(
        SwatchItem("helmet_arctic", "Arctic White", 0xFFF8FAFC.toInt(), 0xFF00E5FF.toInt(), price = 0),
        SwatchItem("helmet_obsidian", "Obsidian Visor", 0xFF1E293B.toInt(), 0xFFFF6B1A.toInt(), price = 120),
        SwatchItem("helmet_red", "GP Crimson", 0xFFEF4444.toInt(), 0xFFFFD13B.toInt(), price = 160),
        SwatchItem("helmet_cyan", "Cyber Aero", 0xFF00E5FF.toInt(), 0xFF0F172A.toInt(), price = 200),
        SwatchItem("helmet_lime", "Track Green", 0xFF22C55E.toInt(), 0xFFF8FAFC.toInt(), price = 220),
        SwatchItem("helmet_gold", "Legend Gold", 0xFFFFD13B.toInt(), 0xFFEC4899.toInt(), price = 380),
    )

    fun skinById(id: String): BodySkinStyle =
        BodySkinStyle.entries.firstOrNull { it.id == id } ?: BodySkinStyle.FACTORY

    fun rimById(id: String): SwatchItem =
        rimColors.firstOrNull { it.id == id } ?: rimColors.first()

    fun outfitById(id: String): SwatchItem =
        riderOutfits.firstOrNull { it.id == id } ?: riderOutfits.first()

    fun helmetById(id: String): SwatchItem =
        helmets.firstOrNull { it.id == id } ?: helmets.first()

    fun trailById(id: String): TireTrailStyle =
        TireTrailStyle.entries.firstOrNull { it.id == id } ?: TireTrailStyle.DUST

    fun speedEffectById(id: String): SpeedEffectStyle =
        SpeedEffectStyle.entries.firstOrNull { it.id == id } ?: SpeedEffectStyle.WIND_STREAKS
}
