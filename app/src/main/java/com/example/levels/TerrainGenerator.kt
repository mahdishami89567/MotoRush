package com.example.levels

import com.example.entities.Coin
import com.example.entities.Obstacle
import com.example.entities.ObstacleType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class TrackBuilder(
    private val levelNumber: Int,
    private val title: String,
    private val subtitle: String,
    private val environment: LevelEnvironment,
    private val difficulty: Int,
    private val isTutorial: Boolean = false,
    private val isSpecialChallenge: Boolean = false,
) {
    private val anchors = mutableListOf<Pair<Float, Float>>()
    private val gaps = mutableListOf<TerrainGap>()
    private val highPlatforms = mutableListOf<HighPlatform>()
    private val obstacles = mutableListOf<Obstacle>()
    private val coins = mutableListOf<Coin>()
    private var cursorX = -8f
    private var cursorY = 0f

    init {
        // Safe flat launch pad
        anchors.add(-12f to 0f)
        anchors.add(-4f to 0f)
        anchors.add(0f to 0f)
        anchors.add(10f to 0f)
        cursorX = 10f
        cursorY = 0f
    }

    fun flat(length: Float, coinLine: Boolean = false): TrackBuilder {
        val nextX = cursorX + length
        if (coinLine && length >= 8f) {
            addCoinRow(cursorX + 2.5f, nextX - 2.5f, cursorY + 1.15f, count = ((length - 4f) / 3f).toInt().coerceIn(2, 6))
        }
        anchors.add(nextX to cursorY)
        cursorX = nextX
        return this
    }

    fun hill(length: Float, heightDelta: Float, sampleStep: Float = 1.5f, coinsAlong: Boolean = false): TrackBuilder {
        val steps = (length / sampleStep).toInt().coerceAtLeast(6)
        val startX = cursorX
        val startY = cursorY
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            // Smooth cosine ease
            val ease = 0.5f * (1f - cos(t * PI.toFloat()))
            val px = startX + length * t
            val py = startY + heightDelta * ease
            anchors.add(px to py)
            if (coinsAlong && i % 3 == 0 && i < steps) {
                coins.add(Coin(px, py + 1.2f))
            }
        }
        cursorX = startX + length
        cursorY = startY + heightDelta
        return this
    }

    fun bump(length: Float, peakHeight: Float, coinsArc: Boolean = true): TrackBuilder {
        val steps = (length / 1.25f).toInt().coerceAtLeast(8)
        val startX = cursorX
        val startY = cursorY
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val offset = sin(t * PI.toFloat()) * peakHeight
            val px = startX + length * t
            val py = startY + offset
            anchors.add(px to py)
        }
        if (coinsArc) {
            addCoinArc(startX + length * 0.2f, startX + length * 0.8f, startY + peakHeight + 1.1f, 1.3f, 4)
        }
        cursorX = startX + length
        return this
    }

    fun ramp(runLength: Float, riseHeight: Float, boostPad: Boolean = false): TrackBuilder {
        val steps = (runLength / 1.2f).toInt().coerceAtLeast(5)
        val startX = cursorX
        val startY = cursorY
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            // Quadratic smooth kick-up ramp
            val py = startY + riseHeight * (t * t * 0.65f + t * 0.35f)
            val px = startX + runLength * t
            anchors.add(px to py)
        }
        if (boostPad) {
            val bx = startX + runLength * 0.55f
            val by = startY + riseHeight * 0.45f
            obstacles.add(
                Obstacle(
                    type = ObstacleType.BOOST_PAD,
                    baseX = bx,
                    baseY = by,
                    width = 3.2f,
                    height = 0.35f,
                )
            )
        }
        cursorX = startX + runLength
        cursorY = startY + riseHeight
        return this
    }

    fun gap(gapWidth: Float, landingDrop: Float = -1.2f, coinArcHeight: Float = 2.6f, coinCount: Int = 4): TrackBuilder {
        val gapStart = cursorX
        val gapEnd = cursorX + gapWidth
        val landingY = cursorY + landingDrop
        gaps.add(TerrainGap(startX = gapStart, endX = gapEnd, pitDepthY = minOf(cursorY, landingY) - 14f))

        // Add arc of coins over the gap
        addCoinArc(
            startX = gapStart + 0.8f,
            endX = gapEnd - 0.8f,
            baseY = maxOf(cursorY, landingY) + 1.1f,
            arcPeak = coinArcHeight,
            count = coinCount,
        )

        // Vertical drop wall into pit and rise out on landing side
        anchors.add(gapStart + 0.05f to cursorY - 12f)
        anchors.add(gapEnd - 0.05f to landingY - 12f)
        anchors.add(gapEnd to landingY)
        // Generous flat/gentle landing pad after gap
        anchors.add(gapEnd + 7f to landingY - 0.4f)
        cursorX = gapEnd + 7f
        cursorY = landingY - 0.4f
        return this
    }

    fun splitPath(length: Float, upperElevation: Float = 4.2f): TrackBuilder {
        // Creates an upper bridge platform plus a lower valley with hazards/coins
        val startX = cursorX
        val endX = cursorX + length
        val upperY = cursorY + upperElevation
        highPlatforms.add(
            HighPlatform(
                startX = startX + 3f,
                endX = endX - 3f,
                startY = upperY,
                endY = upperY,
            )
        )
        // Coins on upper path
        addCoinRow(startX + 5f, endX - 5f, upperY + 1.15f, count = 4)
        // Lower valley dip
        hill(length * 0.45f, -2.5f, coinsAlong = true)
        flat(length * 0.1f)
        hill(length * 0.45f, 2.5f, coinsAlong = false)
        return this
    }

    fun movingPlatformGap(gapWidth: Float, moveX: Float = 2.0f, moveY: Float = 0.8f, speed: Float = 1.6f): TrackBuilder {
        val gapStart = cursorX
        val gapEnd = cursorX + gapWidth
        gaps.add(TerrainGap(startX = gapStart, endX = gapEnd, pitDepthY = cursorY - 14f))
        obstacles.add(
            Obstacle(
                type = ObstacleType.MOVING_PLATFORM,
                baseX = (gapStart + gapEnd) * 0.5f,
                baseY = cursorY + 0.1f,
                width = 4.6f,
                height = 0.55f,
                moveRangeX = moveX,
                moveRangeY = moveY,
                moveSpeed = speed,
                phaseOffset = levelNumber * 0.7f,
            )
        )
        addCoinArc(gapStart + 1.2f, gapEnd - 1.2f, cursorY + 1.6f, 1.5f, 3)
        anchors.add(gapStart + 0.05f to cursorY - 12f)
        anchors.add(gapEnd - 0.05f to cursorY - 12f)
        anchors.add(gapEnd to cursorY)
        anchors.add(gapEnd + 6f to cursorY)
        cursorX = gapEnd + 6f
        return this
    }

    fun sawHazard(offsetBack: Float = 0f, hoverHeight: Float = 2.4f, moveY: Float = 1.1f, speed: Float = 2.0f): TrackBuilder {
        obstacles.add(
            Obstacle(
                type = ObstacleType.SPINNING_SAW,
                baseX = cursorX - offsetBack,
                baseY = cursorY + hoverHeight,
                width = 1.3f,
                height = 1.3f,
                moveRangeX = 0f,
                moveRangeY = moveY,
                moveSpeed = speed,
                phaseOffset = cursorX * 0.13f,
            )
        )
        return this
    }

    fun bouncePad(): TrackBuilder {
        obstacles.add(
            Obstacle(
                type = ObstacleType.BOUNCE_RAMP,
                baseX = cursorX - 2.2f,
                baseY = cursorY + 0.1f,
                width = 2.8f,
                height = 0.45f,
            )
        )
        return this
    }

    fun boostStrip(): TrackBuilder {
        obstacles.add(
            Obstacle(
                type = ObstacleType.BOOST_PAD,
                baseX = cursorX - 2.5f,
                baseY = cursorY,
                width = 3.6f,
                height = 0.3f,
            )
        )
        return this
    }

    fun addCoinRow(startX: Float, endX: Float, y: Float, count: Int) {
        if (count <= 0) return
        for (i in 0 until count) {
            val t = if (count == 1) 0.5f else i.toFloat() / (count - 1)
            coins.add(Coin(startX + (endX - startX) * t, y, bobPhase = i * 0.6f))
        }
    }

    fun addCoinArc(startX: Float, endX: Float, baseY: Float, arcPeak: Float, count: Int) {
        if (count <= 0) return
        for (i in 0 until count) {
            val t = if (count == 1) 0.5f else i.toFloat() / (count - 1)
            val cx = startX + (endX - startX) * t
            val cy = baseY + sin(t * PI.toFloat()) * arcPeak
            coins.add(Coin(cx, cy, bobPhase = i * 0.55f))
        }
    }

    fun build(targetTimeSec: Float, baseRewardCoins: Int): LevelDefinition {
        // Finish straightaway
        flat(10f, coinLine = true)
        val finishX = cursorX - 2f
        flat(22f, coinLine = false)

        val xs = FloatArray(anchors.size) { anchors[it].first }
        val ys = FloatArray(anchors.size) { anchors[it].second }

        return LevelDefinition(
            levelNumber = levelNumber,
            title = title,
            subtitle = subtitle,
            environment = environment,
            difficulty = difficulty,
            isTutorial = isTutorial,
            isSpecialChallenge = isSpecialChallenge,
            finishX = finishX,
            targetTimeSec = targetTimeSec,
            baseRewardCoins = baseRewardCoins,
            terrainX = xs,
            terrainY = ys,
            gaps = gaps.toList(),
            highPlatforms = highPlatforms.toList(),
            obstacles = obstacles.toList(),
            coins = coins.toList(),
        )
    }
}
