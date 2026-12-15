package com.example.levels

object LevelDefinitions {
    val allLevels: List<LevelDefinition> by lazy { buildAll30Levels() }

    private fun buildAll30Levels(): List<LevelDefinition> = listOf(
        // === BIOME 1: GREEN HILLS (Levels 1-5) ===
        TrackBuilder(1, "First Throttle", "Learn gas, brake & your first jump", LevelEnvironment.GREEN_HILLS, 1, isTutorial = true)
            .flat(16f, coinLine = true)
            .bump(14f, 2.2f, coinsArc = true)
            .flat(12f)
            .hill(16f, 2.8f, coinsAlong = true)
            .hill(16f, -2.8f)
            .ramp(10f, 2.6f)
            .flat(16f, coinLine = true)
            .build(targetTimeSec = 13f, baseRewardCoins = 45),

        TrackBuilder(2, "Meadow Rollers", "Chain smooth hills & catch air", LevelEnvironment.GREEN_HILLS, 1)
            .flat(10f, coinLine = true)
            .bump(13f, 2.8f)
            .hill(14f, 3.2f, coinsAlong = true)
            .ramp(9f, 2.8f, boostPad = false)
            .gap(5.2f, landingDrop = -1.6f, coinArcHeight = 2.2f)
            .flat(10f)
            .bump(14f, 3.0f)
            .build(targetTimeSec = 14f, baseRewardCoins = 55),

        TrackBuilder(3, "Clover Ridge", "Try a backflip off the summit ramp", LevelEnvironment.GREEN_HILLS, 2)
            .flat(10f)
            .hill(16f, 4.0f, coinsAlong = true)
            .ramp(10f, 3.2f, boostPad = true)
            .gap(6.8f, landingDrop = -2.0f, coinArcHeight = 3.0f)
            .flat(12f, coinLine = true)
            .bump(14f, 3.2f)
            .hill(14f, -2.5f)
            .build(targetTimeSec = 15f, baseRewardCoins = 65),

        TrackBuilder(4, "Twin Bridges", "Take the high bridge or speed below", LevelEnvironment.GREEN_HILLS, 2)
            .flat(10f)
            .ramp(9f, 2.6f)
            .splitPath(28f, upperElevation = 3.8f)
            .flat(8f)
            .bump(13f, 2.8f)
            .gap(6.0f, landingDrop = -1.2f)
            .flat(10f, coinLine = true)
            .build(targetTimeSec = 16f, baseRewardCoins = 75),

        TrackBuilder(5, "Emerald Sprint", "Green Hills championship run", LevelEnvironment.GREEN_HILLS, 2, isSpecialChallenge = true)
            .flat(8f)
            .ramp(10f, 3.0f, boostPad = true)
            .gap(7.5f, landingDrop = -1.5f, coinArcHeight = 3.2f)
            .bump(12f, 2.8f)
            .movingPlatformGap(10.5f, moveX = 1.6f, moveY = 0.5f, speed = 1.4f)
            .hill(15f, 3.5f, coinsAlong = true)
            .hill(14f, -3.0f)
            .build(targetTimeSec = 17.5f, baseRewardCoins = 95),

        // === BIOME 2: DESERT RIDE (Levels 6-10) ===
        TrackBuilder(6, "Sandstorm Start", "Carve across rolling desert dunes", LevelEnvironment.DESERT_RIDE, 2)
            .flat(10f, coinLine = true)
            .bump(15f, 3.4f)
            .hill(16f, -3.0f, coinsAlong = true)
            .ramp(11f, 3.4f, boostPad = true)
            .gap(7.8f, landingDrop = -1.8f)
            .bump(13f, 2.9f)
            .flat(10f)
            .build(targetTimeSec = 16.5f, baseRewardCoins = 90),

        TrackBuilder(7, "Canyon Leap", "Hit the boost pad to clear wide gullies", LevelEnvironment.DESERT_RIDE, 2)
            .flat(10f)
            .hill(14f, 3.5f)
            .ramp(10f, 3.2f, boostPad = true)
            .gap(8.5f, landingDrop = -2.2f, coinArcHeight = 3.4f, coinCount = 5)
            .flat(10f, coinLine = true)
            .ramp(9f, 2.8f)
            .gap(6.5f, landingDrop = -1.0f)
            .build(targetTimeSec = 17f, baseRewardCoins = 100),

        TrackBuilder(8, "Scorpion Pass", "Watch out for spinning canyon saws", LevelEnvironment.DESERT_RIDE, 3)
            .flat(10f)
            .bump(14f, 3.0f)
            .sawHazard(offsetBack = 6f, hoverHeight = 2.6f, moveY = 1.0f, speed = 1.8f)
            .splitPath(28f, upperElevation = 4.0f)
            .ramp(10f, 3.2f, boostPad = true)
            .gap(7.5f, landingDrop = -1.5f)
            .flat(10f)
            .build(targetTimeSec = 18f, baseRewardCoins = 110),

        TrackBuilder(9, "Mirage Runner", "Bouncing dunes & shifting sandstone barges", LevelEnvironment.DESERT_RIDE, 3)
            .flat(9f)
            .flat(8f).bouncePad()
            .gap(7.0f, landingDrop = 0.5f, coinArcHeight = 3.2f)
            .hill(14f, -2.8f, coinsAlong = true)
            .movingPlatformGap(11.5f, moveX = 2.0f, moveY = 0.9f, speed = 1.6f)
            .bump(14f, 3.4f)
            .build(targetTimeSec = 18.5f, baseRewardCoins = 120),

        TrackBuilder(10, "Sunfire Gorge", "Master double stunts over massive desert cliffs", LevelEnvironment.DESERT_RIDE, 3, isSpecialChallenge = true)
            .flat(10f).boostStrip()
            .ramp(11f, 3.8f, boostPad = true)
            .gap(9.5f, landingDrop = -2.4f, coinArcHeight = 3.8f, coinCount = 5)
            .bump(14f, 3.2f)
            .sawHazard(offsetBack = 6f, hoverHeight = 2.8f, moveY = 1.1f, speed = 2.1f)
            .ramp(10f, 3.3f, boostPad = true)
            .gap(8.2f, landingDrop = -1.6f)
            .build(targetTimeSec = 19.5f, baseRewardCoins = 145),

        // === BIOME 3: SNOW MOUNTAINS (Levels 11-15) ===
        TrackBuilder(11, "Frostline", "Carve down steep alpine powder", LevelEnvironment.SNOW_MOUNTAINS, 3)
            .flat(10f, coinLine = true)
            .hill(16f, 4.2f)
            .hill(18f, -5.2f, coinsAlong = true)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(8.0f, landingDrop = -1.8f)
            .bump(14f, 3.0f)
            .build(targetTimeSec = 17.5f, baseRewardCoins = 130),

        TrackBuilder(12, "Glacier Drop", "Use momentum from the ice chute", LevelEnvironment.SNOW_MOUNTAINS, 3)
            .flat(9f)
            .hill(18f, -4.8f, coinsAlong = true)
            .flat(8f).boostStrip()
            .ramp(11f, 3.8f)
            .gap(9.2f, landingDrop = -2.0f, coinArcHeight = 3.6f, coinCount = 5)
            .movingPlatformGap(11f, moveX = 1.8f, moveY = 0.8f, speed = 1.7f)
            .flat(9f)
            .build(targetTimeSec = 18.5f, baseRewardCoins = 140),

        TrackBuilder(13, "Avalanche Ridge", "Split mountain ledges & icy saws", LevelEnvironment.SNOW_MOUNTAINS, 3)
            .flat(10f)
            .ramp(9f, 2.8f)
            .splitPath(30f, upperElevation = 4.2f)
            .sawHazard(offsetBack = 12f, hoverHeight = 2.5f, moveY = 1.2f, speed = 2.0f)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(8.5f, landingDrop = -1.6f)
            .flat(10f)
            .build(targetTimeSec = 19.5f, baseRewardCoins = 150),

        TrackBuilder(14, "Blizzard Bounce", "Spring-pad launches across frozen chasms", LevelEnvironment.SNOW_MOUNTAINS, 4)
            .flat(9f)
            .bump(14f, 3.2f)
            .flat(8f).bouncePad()
            .gap(8.2f, landingDrop = 0.6f, coinArcHeight = 3.4f)
            .hill(15f, -3.5f, coinsAlong = true)
            .ramp(10f, 3.5f, boostPad = true)
            .gap(8.6f, landingDrop = -1.8f)
            .build(targetTimeSec = 19f, baseRewardCoins = 160),

        TrackBuilder(15, "Summit Crown", "Extreme alpine gauntlet for bold stunt riders", LevelEnvironment.SNOW_MOUNTAINS, 4, isSpecialChallenge = true)
            .flat(10f).boostStrip()
            .ramp(11f, 4.0f, boostPad = true)
            .gap(10.0f, landingDrop = -2.5f, coinArcHeight = 4.0f, coinCount = 5)
            .movingPlatformGap(12f, moveX = 2.2f, moveY = 1.0f, speed = 1.9f)
            .bump(14f, 3.5f)
            .sawHazard(offsetBack = 6f, hoverHeight = 2.7f, moveY = 1.1f, speed = 2.2f)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(8.8f, landingDrop = -1.8f)
            .build(targetTimeSec = 22f, baseRewardCoins = 190),

        // === BIOME 4: SUNSET VALLEY (Levels 16-20) ===
        TrackBuilder(16, "Amber Horizon", "Fast dusk rhythm jumps & clean landings", LevelEnvironment.SUNSET_VALLEY, 3)
            .flat(10f, coinLine = true)
            .bump(13f, 3.0f)
            .bump(13f, 3.2f)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(8.4f, landingDrop = -1.5f)
            .hill(14f, -2.5f, coinsAlong = true)
            .flat(10f)
            .build(targetTimeSec = 18f, baseRewardCoins = 170),

        TrackBuilder(17, "Crimson Canyon", "Upper sky-bridge & lower saw run", LevelEnvironment.SUNSET_VALLEY, 4)
            .flat(10f)
            .ramp(10f, 3.2f)
            .splitPath(32f, upperElevation = 4.4f)
            .sawHazard(offsetBack = 14f, hoverHeight = 2.4f, moveY = 1.0f, speed = 2.1f)
            .ramp(10f, 3.6f, boostPad = true)
            .gap(9.0f, landingDrop = -1.9f, coinArcHeight = 3.8f)
            .flat(10f)
            .build(targetTimeSec = 20f, baseRewardCoins = 180),

        TrackBuilder(18, "Dusk Flyers", "Triple stunt valley with mega boost ramps", LevelEnvironment.SUNSET_VALLEY, 4)
            .flat(9f).boostStrip()
            .ramp(11f, 3.8f, boostPad = true)
            .gap(9.4f, landingDrop = -2.0f, coinArcHeight = 3.8f, coinCount = 5)
            .flat(8f).bouncePad()
            .gap(7.8f, landingDrop = 0.2f, coinArcHeight = 3.4f)
            .bump(14f, 3.4f)
            .build(targetTimeSec = 19.5f, baseRewardCoins = 195),

        TrackBuilder(19, "Shadow Mesa", "Precision timing across shifting cliff plates", LevelEnvironment.SUNSET_VALLEY, 4)
            .flat(10f)
            .movingPlatformGap(12f, moveX = 2.3f, moveY = 0.9f, speed = 1.85f)
            .bump(14f, 3.2f)
            .sawHazard(offsetBack = 7f, hoverHeight = 2.8f, moveY = 1.1f, speed = 2.2f)
            .ramp(11f, 3.8f, boostPad = true)
            .gap(9.5f, landingDrop = -2.2f)
            .flat(10f)
            .build(targetTimeSec = 21f, baseRewardCoins = 210),

        TrackBuilder(20, "Solar Eclipse", "Sunset Valley Pro Cup — chain massive combos", LevelEnvironment.SUNSET_VALLEY, 4, isSpecialChallenge = true)
            .flat(10f).boostStrip()
            .ramp(11f, 4.0f, boostPad = true)
            .gap(10.2f, landingDrop = -2.4f, coinArcHeight = 4.2f, coinCount = 5)
            .splitPath(30f, upperElevation = 4.3f)
            .movingPlatformGap(12f, moveX = 2.2f, moveY = 1.0f, speed = 2.0f)
            .ramp(10f, 3.5f, boostPad = true)
            .gap(9.2f, landingDrop = -1.8f)
            .build(targetTimeSec = 23.5f, baseRewardCoins = 240),

        // === BIOME 5: NEON CITY (Levels 21-25) ===
        TrackBuilder(21, "Cyber Rooftops", "Launch between glowing skyline towers", LevelEnvironment.NEON_CITY, 4)
            .flat(10f).boostStrip()
            .ramp(10f, 3.2f, boostPad = true)
            .gap(8.8f, landingDrop = -1.4f, coinArcHeight = 3.5f)
            .flat(10f, coinLine = true)
            .movingPlatformGap(12f, moveX = 2.2f, moveY = 0.8f, speed = 1.9f)
            .bump(13f, 3.0f)
            .build(targetTimeSec = 19.5f, baseRewardCoins = 220),

        TrackBuilder(22, "Laser District", "Thread the gap above spinning plasma saws", LevelEnvironment.NEON_CITY, 4)
            .flat(10f)
            .bump(14f, 3.2f)
            .sawHazard(offsetBack = 6f, hoverHeight = 2.6f, moveY = 1.2f, speed = 2.3f)
            .flat(8f).bouncePad()
            .gap(8.4f, landingDrop = 0.2f, coinArcHeight = 3.5f)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(9.2f, landingDrop = -1.8f)
            .build(targetTimeSec = 20.5f, baseRewardCoins = 235),

        TrackBuilder(23, "Overdrive Express", "Turbo strips & double sky-rail routes", LevelEnvironment.NEON_CITY, 4)
            .flat(10f).boostStrip()
            .ramp(11f, 3.6f, boostPad = true)
            .gap(9.8f, landingDrop = -2.0f, coinArcHeight = 4.0f, coinCount = 5)
            .splitPath(32f, upperElevation = 4.5f)
            .sawHazard(offsetBack = 15f, hoverHeight = 2.5f, moveY = 1.1f, speed = 2.2f)
            .flat(10f).boostStrip()
            .ramp(10f, 3.5f, boostPad = true)
            .gap(9.2f, landingDrop = -1.8f)
            .build(targetTimeSec = 23f, baseRewardCoins = 250),

        TrackBuilder(24, "Skyline Elevators", "Vertical lift platforms & tight neon hops", LevelEnvironment.NEON_CITY, 5)
            .flat(9f)
            .movingPlatformGap(12.5f, moveX = 2.0f, moveY = 1.2f, speed = 2.0f)
            .bump(13f, 3.2f)
            .movingPlatformGap(12.5f, moveX = 2.4f, moveY = 1.1f, speed = 2.1f)
            .ramp(11f, 3.8f, boostPad = true)
            .gap(9.6f, landingDrop = -2.0f)
            .flat(10f)
            .build(targetTimeSec = 23f, baseRewardCoins = 265),

        TrackBuilder(25, "Circuit Apex", "Neon City Grand Prix — high speed, zero mercy", LevelEnvironment.NEON_CITY, 5, isSpecialChallenge = true)
            .flat(10f).boostStrip()
            .ramp(11f, 4.0f, boostPad = true)
            .gap(10.5f, landingDrop = -2.2f, coinArcHeight = 4.2f, coinCount = 5)
            .sawHazard(offsetBack = 3f, hoverHeight = 2.7f, moveY = 1.2f, speed = 2.4f)
            .flat(8f).bouncePad()
            .gap(8.8f, landingDrop = 0.0f)
            .movingPlatformGap(12f, moveX = 2.4f, moveY = 1.0f, speed = 2.1f)
            .ramp(11f, 3.8f, boostPad = true)
            .gap(9.8f, landingDrop = -2.0f)
            .build(targetTimeSec = 25f, baseRewardCoins = 300),

        // === BIOME 6: FOREST ADVENTURE (Levels 26-30) ===
        TrackBuilder(26, "Timber Trail", "Fast woodland berms & canopy gaps", LevelEnvironment.FOREST_ADVENTURE, 4)
            .flat(10f, coinLine = true)
            .hill(15f, 3.6f, coinsAlong = true)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(9.0f, landingDrop = -2.0f)
            .bump(14f, 3.4f)
            .sawHazard(offsetBack = 6f, hoverHeight = 2.6f, moveY = 1.1f, speed = 2.2f)
            .flat(10f)
            .build(targetTimeSec = 20f, baseRewardCoins = 270),

        TrackBuilder(27, "Mossy Canopy", "High treehouse bridges & mossy drops", LevelEnvironment.FOREST_ADVENTURE, 5)
            .flat(10f)
            .splitPath(32f, upperElevation = 4.4f)
            .ramp(10f, 3.5f, boostPad = true)
            .gap(9.4f, landingDrop = -2.0f, coinArcHeight = 3.8f)
            .movingPlatformGap(12f, moveX = 2.2f, moveY = 1.0f, speed = 2.0f)
            .bump(13f, 3.0f)
            .build(targetTimeSec = 22f, baseRewardCoins = 285),

        TrackBuilder(28, "Rootstorm Gorge", "Bounce springs over tangled timber ravines", LevelEnvironment.FOREST_ADVENTURE, 5)
            .flat(9f).boostStrip()
            .flat(8f).bouncePad()
            .gap(8.8f, landingDrop = 0.4f, coinArcHeight = 3.6f)
            .hill(16f, -3.5f, coinsAlong = true)
            .sawHazard(offsetBack = 7f, hoverHeight = 2.7f, moveY = 1.2f, speed = 2.3f)
            .ramp(11f, 3.8f, boostPad = true)
            .gap(10.0f, landingDrop = -2.2f)
            .flat(10f)
            .build(targetTimeSec = 22.5f, baseRewardCoins = 300),

        TrackBuilder(29, "Wildwood Gauntlet", "Every hazard combined in the twilight woods", LevelEnvironment.FOREST_ADVENTURE, 5)
            .flat(10f)
            .movingPlatformGap(12.5f, moveX = 2.4f, moveY = 1.1f, speed = 2.1f)
            .ramp(10f, 3.4f, boostPad = true)
            .gap(9.4f, landingDrop = -1.8f)
            .splitPath(30f, upperElevation = 4.4f)
            .sawHazard(offsetBack = 14f, hoverHeight = 2.6f, moveY = 1.2f, speed = 2.4f)
            .ramp(10f, 3.6f, boostPad = true)
            .gap(9.6f, landingDrop = -2.0f)
            .build(targetTimeSec = 25f, baseRewardCoins = 325),

        TrackBuilder(30, "MotoRush Legend", "The ultimate 30th stage stunt championship!", LevelEnvironment.FOREST_ADVENTURE, 5, isSpecialChallenge = true)
            .flat(10f).boostStrip()
            .ramp(11f, 4.0f, boostPad = true)
            .gap(10.6f, landingDrop = -2.2f, coinArcHeight = 4.2f, coinCount = 5)
            .bump(14f, 3.6f)
            .sawHazard(offsetBack = 6f, hoverHeight = 2.7f, moveY = 1.2f, speed = 2.4f)
            .movingPlatformGap(12.5f, moveX = 2.4f, moveY = 1.0f, speed = 2.1f)
            .splitPath(32f, upperElevation = 4.5f)
            .flat(8f).bouncePad()
            .gap(9.0f, landingDrop = 0.0f, coinArcHeight = 3.8f)
            .ramp(11f, 4.0f, boostPad = true)
            .gap(10.4f, landingDrop = -2.0f, coinArcHeight = 4.2f, coinCount = 5)
            .build(targetTimeSec = 29f, baseRewardCoins = 500),
    )
}
