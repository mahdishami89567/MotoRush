package com.example.physics

import com.example.entities.Coin
import com.example.entities.Motorcycle
import com.example.entities.Obstacle
import com.example.entities.ObstacleType
import com.example.levels.LevelDefinition
import kotlin.math.abs
import kotlin.math.hypot

data class CollisionEvents(
    val collectedCoins: List<Coin> = emptyList(),
    val hitBoostPad: Boolean = false,
    val hitBouncePad: Boolean = false,
    val crashed: Boolean = false,
    val crashReason: String = "",
    val reachedFinish: Boolean = false,
)

class CollisionDetector {
    fun check(
        bike: Motorcycle,
        level: LevelDefinition,
        terrain: TerrainPhysics,
        coins: List<Coin>,
        obstacles: List<Obstacle>,
        boostCooldownSec: Float,
        bounceCooldownSec: Float,
    ): CollisionEvents {
        val newlyCollected = mutableListOf<Coin>()
        val pickupRadius = 1.30f

        for (coin in coins) {
            if (coin.collected) continue
            val distChassis = hypot(coin.x - bike.x, coin.y - bike.y)
            val distRear = hypot(coin.x - bike.rearWheel.worldX, coin.y - bike.rearWheel.worldY)
            val distFront = hypot(coin.x - bike.frontWheel.worldX, coin.y - bike.frontWheel.worldY)
            if (distChassis <= pickupRadius || distRear <= 0.95f || distFront <= 0.95f) {
                coin.collected = true
                newlyCollected.add(coin)
            }
        }

        // Finish line check
        val finished = bike.x >= level.finishX && !bike.isCrashed

        // Pit fall check
        if (terrain.isInPit(bike.x, bike.y)) {
            return CollisionEvents(
                collectedCoins = newlyCollected,
                crashed = true,
                crashReason = "Fell into chasm",
                reachedFinish = false,
            )
        }

        // Rider head / upside-down chassis collision check
        val hx = bike.headWorldX()
        val hy = bike.headWorldY()
        val headGround = terrain.sampleTerrainOnly(hx)
        // Only crash on head hit if not inside a gap chasm wall drop and head is clearly touching ground
        val inGap = level.gaps.any { hx > it.startX + 0.1f && hx < it.endX - 0.1f }
        if (!inGap && hy - 0.24f <= headGround.y) {
            return CollisionEvents(
                collectedCoins = newlyCollected,
                crashed = true,
                crashReason = "Rider impact",
                reachedFinish = false,
            )
        }

        // Obstacles check
        var boostHit = false
        var bounceHit = false
        for (obs in obstacles) {
            when (obs.type) {
                ObstacleType.SPINNING_SAW -> {
                    val hazardRadius = obs.width * 0.44f
                    val dChassis = hypot(bike.x - obs.currentX, bike.y - obs.currentY)
                    val dHead = hypot(hx - obs.currentX, hy - obs.currentY)
                    if (dChassis < hazardRadius + 0.42f || dHead < hazardRadius + 0.26f) {
                        return CollisionEvents(
                            collectedCoins = newlyCollected,
                            crashed = true,
                            crashReason = "Hit saw hazard",
                            reachedFinish = false,
                        )
                    }
                }
                ObstacleType.BOOST_PAD -> {
                    if (boostCooldownSec <= 0f &&
                        abs(bike.x - obs.currentX) <= obs.width * 0.6f &&
                        abs(bike.y - (obs.currentY + 0.45f)) <= 1.15f
                    ) {
                        boostHit = true
                    }
                }
                ObstacleType.BOUNCE_RAMP -> {
                    if (bounceCooldownSec <= 0f &&
                        abs(bike.x - obs.currentX) <= obs.width * 0.65f &&
                        abs(bike.y - (obs.currentY + 0.45f)) <= 1.25f
                    ) {
                        bounceHit = true
                    }
                }
                ObstacleType.MOVING_PLATFORM -> Unit
            }
        }

        return CollisionEvents(
            collectedCoins = newlyCollected,
            hitBoostPad = boostHit,
            hitBouncePad = bounceHit,
            crashed = false,
            reachedFinish = finished,
        )
    }
}
