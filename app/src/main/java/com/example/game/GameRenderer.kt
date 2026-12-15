package com.example.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.entities.BikeStyle
import com.example.entities.Coin
import com.example.entities.Motorcycle
import com.example.entities.Obstacle
import com.example.entities.ObstacleType
import com.example.entities.ParticleKind
import com.example.entities.ParticlePool
import com.example.entities.PopupPool
import com.example.levels.LevelDefinition
import com.example.levels.LevelEnvironment
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class GameRenderer {
    // Pre-allocated paints & paths for allocation-free 60 FPS Canvas drawing
    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val terrainPath = Path()
    private val terrainTopPath = Path()
    private val parallaxPath = Path()
    private val bikePath = Path()
    private val rectF = RectF()

    private var cachedSkyEnvId: String? = null
    private var cachedSkyHeight: Int = 0
    private var cachedTerrainEnvId: String? = null
    private var terrainShader: LinearGradient? = null

    fun render(
        canvas: Canvas,
        width: Int,
        height: Int,
        level: LevelDefinition,
        bike: Motorcycle,
        camera: GameCamera,
        coins: List<Coin>,
        obstacles: List<Obstacle>,
        particles: ParticlePool,
        popups: PopupPool,
        elapsedTimeSec: Float,
        graphicsQuality: Int, // 0=Low, 1=Medium, 2=High
    ) {
        if (width <= 0 || height <= 0) return
        val env = level.environment

        drawSkyAndAtmosphere(canvas, width, height, env, camera, elapsedTimeSec, graphicsQuality)
        drawParallaxLayers(canvas, width, height, env, camera, graphicsQuality)
        drawTerrainAndPlatforms(canvas, width, height, level, camera, graphicsQuality)
        drawFinishArch(canvas, height, level.finishX, camera, level, elapsedTimeSec)
        drawObstacles(canvas, height, obstacles, camera, elapsedTimeSec)
        drawCoins(canvas, width, height, coins, camera, elapsedTimeSec, graphicsQuality)
        drawParticles(canvas, height, particles, camera)
        drawWorldMotorcycle(canvas, width, height, bike, camera)
        drawPopups(canvas, height, popups, camera)
    }

    private fun drawSkyAndAtmosphere(
        canvas: Canvas,
        width: Int,
        height: Int,
        env: LevelEnvironment,
        camera: GameCamera,
        timeSec: Float,
        quality: Int,
    ) {
        if (cachedSkyEnvId != env.id || cachedSkyHeight != height) {
            cachedSkyEnvId = env.id
            cachedSkyHeight = height
            skyPaint.shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                env.skyTopColor, env.skyBottomColor, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        // Sun or Neon Moon
        val sunX = width * 0.78f - (camera.worldX * 0.35f) % (width * 0.25f)
        val sunY = height * 0.24f
        val sunR = minOf(width, height) * 0.085f
        if (quality >= 1) {
            fillPaint.color = Color.argb(55, Color.red(env.sunColor), Color.green(env.sunColor), Color.blue(env.sunColor))
            canvas.drawCircle(sunX, sunY, sunR * 1.85f, fillPaint)
        }
        fillPaint.color = env.sunColor
        canvas.drawCircle(sunX, sunY, sunR, fillPaint)

        // Stars / Snowflakes / Clouds
        if (env.hasStars && quality >= 1) {
            fillPaint.color = Color.argb(180, 224, 242, 254)
            for (i in 0 until 24) {
                val sx = ((i * 197 + 43) % width).toFloat()
                val sy = ((i * 89 + 29) % (height * 0.55f).toInt()).toFloat()
                val r = if (i % 3 == 0) 2.5f else 1.5f
                canvas.drawCircle(sx, sy, r, fillPaint)
            }
        } else if (quality >= 1 && !env.hasNeonGrid) {
            fillPaint.color = Color.argb(65, 255, 255, 255)
            for (i in 0 until 5) {
                val cx = ((i * 310f - camera.worldX * 3.5f) % (width + 240f) + width + 240f) % (width + 240f) - 120f
                val cy = height * (0.14f + (i % 3) * 0.07f)
                canvas.drawOval(cx - 52f, cy - 16f, cx + 52f, cy + 16f, fillPaint)
                canvas.drawCircle(cx - 22f, cy - 10f, 20f, fillPaint)
                canvas.drawCircle(cx + 16f, cy - 12f, 24f, fillPaint)
            }
        }

        if (env.hasSnowfall && quality >= 1) {
            fillPaint.color = Color.argb(165, 255, 255, 255)
            val flakeCount = if (quality >= 2) 30 else 16
            for (i in 0 until flakeCount) {
                val fx = ((i * 137f - camera.worldX * 14f + sin(timeSec + i) * 18f) % width + width) % width
                val fy = ((i * 97f + timeSec * (45f + (i % 4) * 12f)) % height + height) % height
                canvas.drawCircle(fx, fy, 2.2f + (i % 2), fillPaint)
            }
        }
    }

    private fun drawParallaxLayers(
        canvas: Canvas,
        width: Int,
        height: Int,
        env: LevelEnvironment,
        camera: GameCamera,
        quality: Int,
    ) {
        // Far layer (0.14x)
        fillPaint.color = env.farMountainColor
        parallaxPath.reset()
        val farStep = 140f
        val farOffset = (camera.worldX * camera.pixelsPerMeter * 0.14f)
        val startIdx = (farOffset / farStep).toInt() - 1
        val count = (width / farStep).toInt() + 4
        parallaxPath.moveTo(-farStep, height.toFloat())
        for (i in 0..count) {
            val idx = startIdx + i
            val sx = idx * farStep - farOffset
            val h = if (env.hasNeonGrid) {
                // Skyline buildings
                height * (0.48f + ((idx * 37) and 7) * 0.032f)
            } else {
                height * (0.50f + sin(idx * 0.85f) * 0.10f + cos(idx * 0.35f) * 0.06f)
            }
            if (env.hasNeonGrid) {
                parallaxPath.lineTo(sx, h)
                parallaxPath.lineTo(sx + farStep * 0.86f, h)
                parallaxPath.lineTo(sx + farStep * 0.86f, height * 0.72f)
            } else {
                parallaxPath.lineTo(sx, h)
            }
        }
        parallaxPath.lineTo(width + farStep, height.toFloat())
        parallaxPath.close()
        canvas.drawPath(parallaxPath, fillPaint)

        // Mid layer (0.30x)
        if (quality >= 1) {
            fillPaint.color = env.midHillColor
            parallaxPath.reset()
            val midStep = 110f
            val midOffset = (camera.worldX * camera.pixelsPerMeter * 0.30f)
            val mStart = (midOffset / midStep).toInt() - 1
            val mCount = (width / midStep).toInt() + 4
            parallaxPath.moveTo(-midStep, height.toFloat())
            for (i in 0..mCount) {
                val idx = mStart + i
                val sx = idx * midStep - midOffset
                val h = height * (0.64f + sin(idx * 0.65f + 1.2f) * 0.08f)
                parallaxPath.lineTo(sx, h)
            }
            parallaxPath.lineTo(width + midStep, height.toFloat())
            parallaxPath.close()
            canvas.drawPath(parallaxPath, fillPaint)
        }
    }

    private fun drawTerrainAndPlatforms(
        canvas: Canvas,
        width: Int,
        height: Int,
        level: LevelDefinition,
        camera: GameCamera,
        quality: Int,
    ) {
        val env = level.environment
        val xs = level.terrainX
        val ys = level.terrainY
        if (xs.size < 2) return

        val leftWorldX = camera.worldX - (width * 0.42f) / camera.pixelsPerMeter - 3f
        val rightWorldX = camera.worldX + (width * 0.72f) / camera.pixelsPerMeter + 3f

        var firstIdx = 0
        while (firstIdx < xs.lastIndex - 1 && xs[firstIdx + 1] < leftWorldX) {
            firstIdx++
        }
        var lastIdx = firstIdx
        while (lastIdx < xs.lastIndex && xs[lastIdx] < rightWorldX) {
            lastIdx++
        }
        lastIdx = lastIdx.coerceAtMost(xs.lastIndex)

        terrainPath.reset()
        terrainTopPath.reset()

        val startSx = camera.toScreenX(xs[firstIdx], width)
        val startSy = camera.toScreenY(ys[firstIdx], height)
        terrainPath.moveTo(startSx, height.toFloat() + 60f)
        terrainPath.lineTo(startSx, startSy)
        terrainTopPath.moveTo(startSx, startSy)

        for (i in (firstIdx + 1)..lastIdx) {
            val sx = camera.toScreenX(xs[i], width)
            val sy = camera.toScreenY(ys[i], height)
            terrainPath.lineTo(sx, sy)
            terrainTopPath.lineTo(sx, sy)
        }
        val endSx = camera.toScreenX(xs[lastIdx], width)
        terrainPath.lineTo(endSx, height.toFloat() + 60f)
        terrainPath.close()

        if (cachedTerrainEnvId != env.id || terrainShader == null) {
            cachedTerrainEnvId = env.id
            terrainShader = LinearGradient(
                0f, height * 0.45f, 0f, height.toFloat(),
                env.terrainFillTopColor, env.terrainFillBottomColor, Shader.TileMode.CLAMP,
            )
        }
        fillPaint.shader = terrainShader
        canvas.drawPath(terrainPath, fillPaint)
        fillPaint.shader = null

        // Top crust stroke
        strokePaint.color = env.terrainTopColor
        strokePaint.strokeWidth = (camera.pixelsPerMeter * 0.24f).coerceIn(5f, 12f)
        canvas.drawPath(terrainTopPath, strokePaint)

        // Neon glow line or grass highlight
        if (quality >= 1) {
            strokePaint.color = Color.argb(90, Color.red(env.accentGlowColor), Color.green(env.accentGlowColor), Color.blue(env.accentGlowColor))
            strokePaint.strokeWidth = (camera.pixelsPerMeter * 0.45f).coerceIn(8f, 18f)
            canvas.drawPath(terrainTopPath, strokePaint)
        }

        // High split-path platforms
        for (p in level.highPlatforms) {
            if (p.endX < leftWorldX || p.startX > rightWorldX) continue
            val x0 = camera.toScreenX(p.startX, width)
            val y0 = camera.toScreenY(p.startY, height)
            val x1 = camera.toScreenX(p.endX, width)
            val y1 = camera.toScreenY(p.endY, height)
            val deckThick = (camera.pixelsPerMeter * 0.34f).coerceIn(7f, 14f)

            // Support pillars
            strokePaint.color = Color.argb(135, 30, 41, 59)
            strokePaint.strokeWidth = 6f
            canvas.drawLine(x0 + 24f, y0, x0 + 24f, y0 + camera.pixelsPerMeter * 4.5f, strokePaint)
            canvas.drawLine(x1 - 24f, y1, x1 - 24f, y1 + camera.pixelsPerMeter * 4.5f, strokePaint)

            strokePaint.color = Color.parseColor("#334155")
            strokePaint.strokeWidth = deckThick
            canvas.drawLine(x0, y0 + deckThick * 0.35f, x1, y1 + deckThick * 0.35f, strokePaint)

            strokePaint.color = env.terrainTopColor
            strokePaint.strokeWidth = deckThick * 0.45f
            canvas.drawLine(x0, y0, x1, y1, strokePaint)
        }
    }

    private fun drawObstacles(
        canvas: Canvas,
        height: Int,
        obstacles: List<Obstacle>,
        camera: GameCamera,
        timeSec: Float,
    ) {
        val width = canvas.width
        val ppm = camera.pixelsPerMeter
        for (obs in obstacles) {
            val sx = camera.toScreenX(obs.currentX, width)
            val sy = camera.toScreenY(obs.currentY, height)
            if (sx < -180f || sx > width + 180f) continue

            val hw = obs.width * 0.5f * ppm
            val hh = obs.height * 0.5f * ppm
            when (obs.type) {
                ObstacleType.MOVING_PLATFORM -> {
                    rectF.set(sx - hw, sy - hh, sx + hw, sy + hh)
                    fillPaint.color = Color.parseColor("#1E293B")
                    canvas.drawRoundRect(rectF, 8f, 8f, fillPaint)
                    strokePaint.color = Color.parseColor("#00E5FF")
                    strokePaint.strokeWidth = 4f
                    canvas.drawRoundRect(rectF, 8f, 8f, strokePaint)
                    // Hover thrusters
                    val pulse = 0.7f + 0.3f * sin(timeSec * 12f)
                    fillPaint.color = Color.argb((170 * pulse).toInt(), 0, 229, 255)
                    canvas.drawCircle(sx - hw * 0.55f, sy + hh + 5f, 6f, fillPaint)
                    canvas.drawCircle(sx + hw * 0.55f, sy + hh + 5f, 6f, fillPaint)
                }
                ObstacleType.SPINNING_SAW -> {
                    val radius = obs.width * 0.45f * ppm
                    // Danger aura
                    fillPaint.color = Color.argb(60, 239, 68, 68)
                    canvas.drawCircle(sx, sy, radius * 1.25f, fillPaint)
                    canvas.save()
                    canvas.rotate(Math.toDegrees(obs.rotationRad.toDouble()).toFloat(), sx, sy)
                    fillPaint.color = Color.parseColor("#CBD5E1")
                    val teeth = 10
                    for (t in 0 until teeth) {
                        val a = t * (2f * PI.toFloat() / teeth)
                        val tx = sx + cos(a) * radius * 1.05f
                        val ty = sy + sin(a) * radius * 1.05f
                        canvas.drawCircle(tx, ty, radius * 0.20f, fillPaint)
                    }
                    fillPaint.color = Color.parseColor("#475569")
                    canvas.drawCircle(sx, sy, radius * 0.84f, fillPaint)
                    fillPaint.color = Color.parseColor("#EF4444")
                    canvas.drawCircle(sx, sy, radius * 0.34f, fillPaint)
                    canvas.restore()
                }
                ObstacleType.BOOST_PAD -> {
                    rectF.set(sx - hw, sy - hh, sx + hw, sy + hh)
                    fillPaint.color = Color.parseColor("#00E5FF")
                    canvas.drawRoundRect(rectF, 6f, 6f, fillPaint)
                    // Chevrons
                    strokePaint.color = Color.parseColor("#091430")
                    strokePaint.strokeWidth = 4f
                    val shift = (timeSec * 36f) % 24f
                    for (k in -1..1) {
                        val cx = sx + k * 20f + shift - 12f
                        canvas.drawLine(cx - 6f, sy - hh * 0.5f, cx + 4f, sy, strokePaint)
                        canvas.drawLine(cx + 4f, sy, cx - 6f, sy + hh * 0.5f, strokePaint)
                    }
                }
                ObstacleType.BOUNCE_RAMP -> {
                    rectF.set(sx - hw, sy - hh, sx + hw, sy + hh)
                    fillPaint.color = Color.parseColor("#FF6B1A")
                    canvas.drawRoundRect(rectF, 8f, 8f, fillPaint)
                    strokePaint.color = Color.parseColor("#FFD13B")
                    strokePaint.strokeWidth = 3.5f
                    canvas.drawRoundRect(rectF, 8f, 8f, strokePaint)
                }
            }
        }
    }

    private fun drawCoins(
        canvas: Canvas,
        width: Int,
        height: Int,
        coins: List<Coin>,
        camera: GameCamera,
        timeSec: Float,
        quality: Int,
    ) {
        val ppm = camera.pixelsPerMeter
        for (coin in coins) {
            if (coin.collected) continue
            val sx = camera.toScreenX(coin.x, width)
            if (sx < -60f || sx > width + 60f) continue
            val bob = sin(timeSec * 4.2f + coin.bobPhase) * 0.12f
            val sy = camera.toScreenY(coin.y + bob, height)
            val r = coin.radius * ppm * 0.65f
            val spinScale = abs(cos(timeSec * 3.8f + coin.bobPhase)).coerceAtLeast(0.28f)

            if (quality >= 1) {
                fillPaint.color = Color.argb(60, 255, 209, 59)
                canvas.drawCircle(sx, sy, r * 1.45f, fillPaint)
            }
            rectF.set(sx - r * spinScale, sy - r, sx + r * spinScale, sy + r)
            fillPaint.color = Color.parseColor("#FFD13B")
            canvas.drawOval(rectF, fillPaint)
            strokePaint.color = Color.parseColor("#D97706")
            strokePaint.strokeWidth = 2.5f
            canvas.drawOval(rectF, strokePaint)

            if (spinScale > 0.55f) {
                fillPaint.color = Color.parseColor("#FEF08A")
                canvas.drawRect(sx - r * 0.14f, sy - r * 0.42f, sx + r * 0.14f, sy + r * 0.42f, fillPaint)
            }
        }
    }

    private fun drawFinishArch(
        canvas: Canvas,
        height: Int,
        finishX: Float,
        camera: GameCamera,
        level: LevelDefinition,
        timeSec: Float,
    ) {
        val width = canvas.width
        val sx = camera.toScreenX(finishX, width)
        if (sx < -160f || sx > width + 160f) return

        // Find ground Y near finish
        val xs = level.terrainX
        val ys = level.terrainY
        var groundY = 0f
        for (i in 0 until xs.lastIndex) {
            if (finishX in xs[i]..xs[i + 1]) {
                groundY = ys[i]
                break
            }
        }
        val baseSy = camera.toScreenY(groundY, height)
        val archH = camera.pixelsPerMeter * 4.2f

        // Finish pole
        strokePaint.color = Color.parseColor("#F8FAFC")
        strokePaint.strokeWidth = 8f
        canvas.drawLine(sx, baseSy, sx, baseSy - archH, strokePaint)

        // Checkered flag waving
        val flagW = camera.pixelsPerMeter * 2.2f
        val flagH = camera.pixelsPerMeter * 1.15f
        val cols = 4
        val rows = 2
        val cw = flagW / cols
        val ch = flagH / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val wave = sin(timeSec * 6f + c * 0.9f) * 3f
                fillPaint.color = if ((r + c) % 2 == 0) Color.WHITE else Color.parseColor("#0F172A")
                canvas.drawRect(
                    sx + c * cw,
                    baseSy - archH + r * ch + wave,
                    sx + (c + 1) * cw,
                    baseSy - archH + (r + 1) * ch + wave,
                    fillPaint,
                )
            }
        }

        // Glow beacon
        fillPaint.color = Color.argb(65, 34, 197, 94)
        canvas.drawRect(sx - 12f, baseSy - archH, sx + 12f, baseSy, fillPaint)
    }

    private fun drawParticles(canvas: Canvas, height: Int, particles: ParticlePool, camera: GameCamera) {
        val width = canvas.width
        val ppm = camera.pixelsPerMeter
        for (p in particles.items) {
            if (!p.active) continue
            val sx = camera.toScreenX(p.x, width)
            if (sx < -40f || sx > width + 40f) continue
            val sy = camera.toScreenY(p.y, height)
            val alpha = ((p.life / p.maxLife) * 255f).toInt().coerceIn(0, 255)
            fillPaint.color = Color.argb(alpha, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            val r = p.size * ppm
            when (p.kind) {
                ParticleKind.CONFETTI, ParticleKind.CRASH_DEBRIS -> {
                    canvas.save()
                    canvas.rotate(Math.toDegrees(p.rotation.toDouble()).toFloat(), sx, sy)
                    canvas.drawRect(sx - r, sy - r * 0.55f, sx + r, sy + r * 0.55f, fillPaint)
                    canvas.restore()
                }
                else -> canvas.drawCircle(sx, sy, r, fillPaint)
            }
        }
    }

    private fun drawPopups(canvas: Canvas, height: Int, popups: PopupPool, camera: GameCamera) {
        val width = canvas.width
        for (p in popups.items) {
            if (!p.active) continue
            val sx = camera.toScreenX(p.worldX, width).coerceIn(130f, width - 130f)
            val sy = camera.toScreenY(p.worldY, height).coerceIn(80f, height - 100f)
            val alpha = ((p.life / p.maxLife).coerceIn(0f, 1f) * 255f).toInt()

            textPaint.textSize = (camera.pixelsPerMeter * 0.72f).coerceIn(22f, 36f)
            textPaint.color = Color.argb(alpha, 9, 20, 48)
            canvas.drawText(p.text, sx + 2f, sy + 2f, textPaint)
            textPaint.color = Color.argb(alpha, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawText(p.text, sx, sy, textPaint)

            if (p.subText.isNotEmpty()) {
                textPaint.textSize = (camera.pixelsPerMeter * 0.46f).coerceIn(15f, 24f)
                textPaint.color = Color.argb(alpha, 255, 255, 255)
                canvas.drawText(p.subText, sx, sy + textPaint.textSize * 1.15f, textPaint)
            }
        }
    }

    private fun drawWorldMotorcycle(canvas: Canvas, width: Int, height: Int, bike: Motorcycle, camera: GameCamera) {
        val ppm = camera.pixelsPerMeter
        val rearSx = camera.toScreenX(bike.rearWheel.worldX, width)
        val rearSy = camera.toScreenY(bike.rearWheel.worldY, height)
        val frontSx = camera.toScreenX(bike.frontWheel.worldX, width)
        val frontSy = camera.toScreenY(bike.frontWheel.worldY, height)
        val chassisSx = camera.toScreenX(bike.x, width)
        val chassisSy = camera.toScreenY(bike.y, height)

        drawWheel(canvas, rearSx, rearSy, bike.rearWheel.radius * ppm, bike.rearWheel.spinAngleRad, bike.primaryColor, bike.accentColor)
        drawWheel(canvas, frontSx, frontSy, bike.frontWheel.radius * ppm, bike.frontWheel.spinAngleRad, bike.primaryColor, bike.accentColor)

        canvas.save()
        canvas.translate(chassisSx, chassisSy)
        canvas.rotate(-Math.toDegrees(bike.angleRad.toDouble()).toFloat())
        drawMotorcycleBodyAndRider(
            canvas = canvas,
            ppm = ppm,
            style = bike.spec.style,
            primaryColor = bike.primaryColor,
            accentColor = bike.accentColor,
            riderLean = bike.riderLean,
            throttle = bike.throttleAmount,
            isCrashed = bike.isCrashed,
            wheelBaseM = bike.spec.wheelBaseM,
            rearSusp = bike.rearWheel.suspensionCompression,
            frontSusp = bike.frontWheel.suspensionCompression,
        )
        canvas.restore()
    }

    private fun drawWheel(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radiusPx: Float,
        spinRad: Float,
        rimColor: Int,
        accentColor: Int,
    ) {
        // Tire
        fillPaint.color = Color.parseColor("#0F172A")
        canvas.drawCircle(cx, cy, radiusPx, fillPaint)
        strokePaint.color = Color.parseColor("#334155")
        strokePaint.strokeWidth = radiusPx * 0.22f
        canvas.drawCircle(cx, cy, radiusPx * 0.86f, strokePaint)

        // Rim ring
        strokePaint.color = rimColor
        strokePaint.strokeWidth = radiusPx * 0.14f
        canvas.drawCircle(cx, cy, radiusPx * 0.56f, strokePaint)

        // Rotating spokes
        strokePaint.color = Color.parseColor("#CBD5E1")
        strokePaint.strokeWidth = (radiusPx * 0.08f).coerceAtLeast(1.8f)
        for (i in 0 until 5) {
            val a = spinRad + i * (2f * PI.toFloat() / 5f)
            canvas.drawLine(
                cx,
                cy,
                cx + cos(a) * radiusPx * 0.54f,
                cy + sin(a) * radiusPx * 0.54f,
                strokePaint,
            )
        }
        // Hub
        fillPaint.color = accentColor
        canvas.drawCircle(cx, cy, radiusPx * 0.18f, fillPaint)
    }

    fun drawMotorcycleBodyAndRider(
        canvas: Canvas,
        ppm: Float,
        style: BikeStyle,
        primaryColor: Int,
        accentColor: Int,
        riderLean: Float,
        throttle: Float,
        isCrashed: Boolean,
        wheelBaseM: Float,
        rearSusp: Float = 0f,
        frontSusp: Float = 0f,
    ) {
        val halfBase = wheelBaseM * 0.5f * ppm

        // Suspension swingarms & forks
        strokePaint.color = Color.parseColor("#94A3B8")
        strokePaint.strokeWidth = (ppm * 0.12f).coerceAtLeast(3f)
        canvas.drawLine(-halfBase, -rearSusp * ppm, -0.15f * ppm, -0.35f * ppm, strokePaint)
        canvas.drawLine(halfBase, -frontSusp * ppm, 0.34f * ppm, -0.78f * ppm, strokePaint)

        // Exhaust flame when throttling
        if (throttle > 0.35f && !isCrashed) {
            val flameLen = (0.35f + throttle * 0.45f) * ppm
            fillPaint.color = Color.parseColor("#FF6B1A")
            bikePath.reset()
            bikePath.moveTo(-0.78f * ppm, -0.25f * ppm)
            bikePath.lineTo(-0.78f * ppm - flameLen, -0.18f * ppm)
            bikePath.lineTo(-0.78f * ppm, -0.10f * ppm)
            bikePath.close()
            canvas.drawPath(bikePath, fillPaint)
        }

        // Exhaust pipe
        strokePaint.color = Color.parseColor("#64748B")
        strokePaint.strokeWidth = (ppm * 0.11f).coerceAtLeast(3f)
        canvas.drawLine(-0.15f * ppm, -0.16f * ppm, -0.78f * ppm, -0.24f * ppm, strokePaint)

        // Engine block
        fillPaint.color = Color.parseColor("#334155")
        rectF.set(-0.24f * ppm, -0.38f * ppm, 0.24f * ppm, -0.04f * ppm)
        canvas.drawRoundRect(rectF, 4f, 4f, fillPaint)

        // Frame & fairing tailored per BikeStyle
        fillPaint.color = primaryColor
        bikePath.reset()
        when (style) {
            BikeStyle.CHOPPER_STUNT -> {
                bikePath.moveTo(-0.70f * ppm, -0.38f * ppm)
                bikePath.lineTo(-0.10f * ppm, -0.44f * ppm)
                bikePath.lineTo(0.42f * ppm, -0.78f * ppm)
                bikePath.lineTo(0.68f * ppm, -0.68f * ppm)
                bikePath.lineTo(0.18f * ppm, -0.28f * ppm)
                bikePath.lineTo(-0.55f * ppm, -0.22f * ppm)
            }
            BikeStyle.CYBER_RACER, BikeStyle.APEX_PRO -> {
                bikePath.moveTo(-0.78f * ppm, -0.52f * ppm)
                bikePath.lineTo(-0.18f * ppm, -0.56f * ppm)
                bikePath.lineTo(0.55f * ppm, -0.74f * ppm)
                bikePath.lineTo(0.84f * ppm, -0.46f * ppm)
                bikePath.lineTo(0.28f * ppm, -0.24f * ppm)
                bikePath.lineTo(-0.52f * ppm, -0.30f * ppm)
            }
            BikeStyle.MONSTER_CROSS -> {
                bikePath.moveTo(-0.80f * ppm, -0.54f * ppm)
                bikePath.lineTo(-0.12f * ppm, -0.66f * ppm)
                bikePath.lineTo(0.50f * ppm, -0.82f * ppm)
                bikePath.lineTo(0.82f * ppm, -0.54f * ppm)
                bikePath.lineTo(0.22f * ppm, -0.26f * ppm)
                bikePath.lineTo(-0.58f * ppm, -0.28f * ppm)
            }
            else -> {
                // Dirt / Trial / Sport MX / Enduro
                bikePath.moveTo(-0.76f * ppm, -0.48f * ppm)
                bikePath.lineTo(-0.15f * ppm, -0.54f * ppm)
                bikePath.lineTo(0.45f * ppm, -0.76f * ppm)
                bikePath.lineTo(0.78f * ppm, -0.54f * ppm)
                bikePath.lineTo(0.26f * ppm, -0.28f * ppm)
                bikePath.lineTo(-0.50f * ppm, -0.28f * ppm)
            }
        }
        bikePath.close()
        canvas.drawPath(bikePath, fillPaint)

        // Accent racing stripe & front fender
        strokePaint.color = accentColor
        strokePaint.strokeWidth = (ppm * 0.08f).coerceAtLeast(2.2f)
        canvas.drawLine(-0.42f * ppm, -0.44f * ppm, 0.36f * ppm, -0.66f * ppm, strokePaint)

        // Handlebars
        strokePaint.color = Color.parseColor("#E2E8F0")
        strokePaint.strokeWidth = (ppm * 0.07f).coerceAtLeast(2f)
        canvas.drawLine(0.32f * ppm, -0.74f * ppm, 0.24f * ppm, -0.92f * ppm, strokePaint)

        // Seat
        fillPaint.color = Color.parseColor("#0F172A")
        rectF.set(-0.45f * ppm, -0.58f * ppm, 0.06f * ppm, -0.46f * ppm)
        canvas.drawRoundRect(rectF, 4f, 4f, fillPaint)

        // Rider (animated lean)
        if (!isCrashed) {
            canvas.save()
            canvas.translate(-0.18f * ppm, -0.54f * ppm)
            canvas.rotate(Math.toDegrees(riderLean.toDouble()).toFloat())

            // Leg
            strokePaint.color = Color.parseColor("#1E293B")
            strokePaint.strokeWidth = (ppm * 0.14f).coerceAtLeast(3.5f)
            canvas.drawLine(0f, 0f, 0.14f * ppm, 0.28f * ppm, strokePaint)

            // Torso jacket
            strokePaint.color = primaryColor
            strokePaint.strokeWidth = (ppm * 0.18f).coerceAtLeast(4.5f)
            canvas.drawLine(0f, 0f, 0.18f * ppm, -0.36f * ppm, strokePaint)

            // Arm gripping handlebar
            strokePaint.color = Color.parseColor("#E2E8F0")
            strokePaint.strokeWidth = (ppm * 0.10f).coerceAtLeast(2.8f)
            canvas.drawLine(0.16f * ppm, -0.30f * ppm, 0.42f * ppm, -0.35f * ppm, strokePaint)

            // Helmet
            val hx = 0.22f * ppm
            val hy = -0.52f * ppm
            fillPaint.color = Color.parseColor("#F8FAFC")
            canvas.drawCircle(hx, hy, 0.19f * ppm, fillPaint)
            // Helmet visor
            fillPaint.color = accentColor
            rectF.set(hx + 0.03f * ppm, hy - 0.08f * ppm, hx + 0.19f * ppm, hy + 0.04f * ppm)
            canvas.drawRoundRect(rectF, 3f, 3f, fillPaint)
            canvas.restore()
        }
    }
}
