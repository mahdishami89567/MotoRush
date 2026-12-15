package com.example.physics

import com.example.entities.Obstacle
import com.example.entities.ObstacleType
import com.example.levels.LevelDefinition
import kotlin.math.atan2
import kotlin.math.hypot

data class SurfaceHit(
    val y: Float,
    val normalX: Float,
    val normalY: Float,
    val slopeAngleRad: Float,
    val isMovingPlatform: Boolean = false,
    val platformDeltaX: Float = 0f,
)

class TerrainPhysics(private val level: LevelDefinition) {
    private val xs = level.terrainX
    private val ys = level.terrainY

    fun sampleTerrainOnly(x: Float): SurfaceHit {
        if (xs.isEmpty()) return SurfaceHit(0f, 0f, 1f, 0f)
        if (x <= xs[0]) return SurfaceHit(ys[0], 0f, 1f, 0f)
        val last = xs.lastIndex
        if (x >= xs[last]) return SurfaceHit(ys[last], 0f, 1f, 0f)

        // Binary search segment
        var lo = 0
        var hi = last - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (x < xs[mid]) {
                hi = mid - 1
            } else if (x > xs[mid + 1]) {
                lo = mid + 1
            } else {
                lo = mid
                break
            }
        }
        val i = lo.coerceIn(0, last - 1)
        val x0 = xs[i]
        val y0 = ys[i]
        val x1 = xs[i + 1]
        val y1 = ys[i + 1]
        val dx = (x1 - x0).coerceAtLeast(0.0001f)
        val t = ((x - x0) / dx).coerceIn(0f, 1f)
        val y = y0 + (y1 - y0) * t
        val dy = y1 - y0
        val len = hypot(dx, dy).coerceAtLeast(0.0001f)
        val nx = -dy / len
        val ny = dx / len
        val slope = atan2(dy, dx)
        return SurfaceHit(y = y, normalX = nx, normalY = ny, slopeAngleRad = slope)
    }

    /**
     * Samples the highest rideable surface at (x, wheelBottomY) considering:
     * 1) Base terrain
     * 2) One-way high split-path platforms (if wheel is above or slightly inside top surface)
     * 3) Moving platforms
     */
    fun sampleRideableSurface(
        x: Float,
        wheelCenterY: Float,
        wheelRadius: Float,
        obstacles: List<Obstacle>,
    ): SurfaceHit {
        var best = sampleTerrainOnly(x)
        val wheelBottom = wheelCenterY - wheelRadius

        // Check high one-way platforms
        for (p in level.highPlatforms) {
            if (x in p.startX..p.endX) {
                val t = ((x - p.startX) / (p.endX - p.startX).coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                val py = p.startY + (p.endY - p.startY) * t
                // One-way platform: only support if wheel wasn't far below it
                if (wheelCenterY >= py - 0.35f && py > best.y && wheelBottom <= py + 0.55f) {
                    val dx = p.endX - p.startX
                    val dy = p.endY - p.startY
                    val len = hypot(dx, dy).coerceAtLeast(0.001f)
                    best = SurfaceHit(
                        y = py,
                        normalX = -dy / len,
                        normalY = dx / len,
                        slopeAngleRad = atan2(dy, dx),
                    )
                } else if (wheelCenterY >= py - 0.35f && py > best.y) {
                    // Still track as ground below wheel for height check
                    val dx = p.endX - p.startX
                    val dy = p.endY - p.startY
                    val len = hypot(dx, dy).coerceAtLeast(0.001f)
                    best = SurfaceHit(
                        y = py,
                        normalX = -dy / len,
                        normalY = dx / len,
                        slopeAngleRad = atan2(dy, dx),
                    )
                }
            }
        }

        // Check moving platforms
        for (obs in obstacles) {
            if (obs.type != ObstacleType.MOVING_PLATFORM) continue
            val halfW = obs.width * 0.5f
            if (x >= obs.currentX - halfW && x <= obs.currentX + halfW) {
                val topY = obs.currentY + obs.height * 0.5f
                if (wheelCenterY >= topY - 0.45f && topY > best.y) {
                    best = SurfaceHit(
                        y = topY,
                        normalX = 0f,
                        normalY = 1f,
                        slopeAngleRad = 0f,
                        isMovingPlatform = true,
                    )
                }
            }
        }

        return best
    }

    fun isInPit(x: Float, y: Float): Boolean {
        for (gap in level.gaps) {
            if (x > gap.startX + 0.1f && x < gap.endX - 0.1f && y < gap.pitDepthY + 4.5f) {
                return true
            }
        }
        return y < -24f
    }
}
