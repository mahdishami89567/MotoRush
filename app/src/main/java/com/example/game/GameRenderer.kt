package com.example.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.entities.BikeCustomization
import com.example.entities.BikeStyle
import com.example.entities.BodySkinStyle
import com.example.entities.Coin
import com.example.entities.CustomizationCatalog
import com.example.entities.Motorcycle
import com.example.entities.MotorcycleSpec
import com.example.entities.Obstacle
import com.example.entities.ObstacleType
import com.example.entities.ParticleKind
import com.example.entities.ParticlePool
import com.example.entities.PopupPool
import com.example.entities.SpeedEffectStyle
import com.example.entities.WheelSpokeStyle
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
        graphicsQuality: Int,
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
        drawSpeedWindLines(canvas, width, height, bike, elapsedTimeSec, graphicsQuality)
        drawWorldMotorcycle(canvas, width, height, bike, camera)
        drawPopups(canvas, height, popups, camera)
    }

    private fun drawSpeedWindLines(
        canvas: Canvas,
        width: Int,
        height: Int,
        bike: Motorcycle,
        timeSec: Float,
        quality: Int,
    ) {
        if (quality == 0 || bike.isCrashed || bike.vx < 16f) return
        val speedEffect = CustomizationCatalog.speedEffectById(bike.customization.speedEffectId)
        val alpha = (((bike.vx - 16f) / 14f).coerceIn(0f, 1f) * 145f).toInt()
        strokePaint.color = Color.argb(
            alpha,
            Color.red(speedEffect.colorHex),
            Color.green(speedEffect.colorHex),
            Color.blue(speedEffect.colorHex),
        )
        strokePaint.strokeWidth = if (speedEffect == SpeedEffectStyle.LIGHTNING_ARC) 3.5f else 2.5f
        for (i in 0 until 8) {
            val sx = ((width + 200f) - ((timeSec * 980f + i * 247f) % (width + 240f)))
            val sy = height * (0.15f + (i * 0.09f))
            val len = 65f + (i % 3) * 35f
            if (speedEffect == SpeedEffectStyle.LIGHTNING_ARC) {
                canvas.drawLine(sx, sy, sx + len * 0.5f, sy - 6f, strokePaint)
                canvas.drawLine(sx + len * 0.5f, sy - 6f, sx + len, sy + 4f, strokePaint)
            } else {
                canvas.drawLine(sx, sy, sx + len, sy, strokePaint)
            }
        }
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

        val sunX = width * 0.78f - (camera.worldX * 0.35f) % (width * 0.25f)
        val sunY = height * 0.24f
        val sunR = minOf(width, height) * 0.085f
        if (quality >= 1) {
            fillPaint.color = Color.argb(55, Color.red(env.sunColor), Color.green(env.sunColor), Color.blue(env.sunColor))
            canvas.drawCircle(sunX, sunY, sunR * 1.85f, fillPaint)
        }
        fillPaint.color = env.sunColor
        canvas.drawCircle(sunX, sunY, sunR, fillPaint)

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

        strokePaint.color = env.terrainTopColor
        strokePaint.strokeWidth = (camera.pixelsPerMeter * 0.24f).coerceIn(5f, 12f)
        canvas.drawPath(terrainTopPath, strokePaint)

        if (quality >= 1) {
            strokePaint.color = Color.argb(90, Color.red(env.accentGlowColor), Color.green(env.accentGlowColor), Color.blue(env.accentGlowColor))
            strokePaint.strokeWidth = (camera.pixelsPerMeter * 0.45f).coerceIn(8f, 18f)
            canvas.drawPath(terrainTopPath, strokePaint)
        }

        for (p in level.highPlatforms) {
            if (p.endX < leftWorldX || p.startX > rightWorldX) continue
            val x0 = camera.toScreenX(p.startX, width)
            val y0 = camera.toScreenY(p.startY, height)
            val x1 = camera.toScreenX(p.endX, width)
            val y1 = camera.toScreenY(p.endY, height)
            val deckThick = (camera.pixelsPerMeter * 0.34f).coerceIn(7f, 14f)

            strokePaint.color = Color.argb(135, 30, 41, 59)
            strokePaint.strokeWidth = 6f
            canvas.drawLine(x0 + 24f, y0, x0 + 24f, y0 + camera.pixelsPerMeter * 4.5f, strokePaint)
            canvas.drawLine(x1 - 24f, y1, x1 - 24f, y1 + camera.pixelsPerMeter * 4.5f, strokePaint)

            strokePaint.color = 0xFF334155.toInt()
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
                    fillPaint.color = 0xFF1E293B.toInt()
                    canvas.drawRoundRect(rectF, 8f, 8f, fillPaint)
                    strokePaint.color = 0xFF00E5FF.toInt()
                    strokePaint.strokeWidth = 4f
                    canvas.drawRoundRect(rectF, 8f, 8f, strokePaint)
                    val pulse = 0.7f + 0.3f * sin(timeSec * 12f)
                    fillPaint.color = Color.argb((170 * pulse).toInt(), 0, 229, 255)
                    canvas.drawCircle(sx - hw * 0.55f, sy + hh + 5f, 6f, fillPaint)
                    canvas.drawCircle(sx + hw * 0.55f, sy + hh + 5f, 6f, fillPaint)
                }
                ObstacleType.SPINNING_SAW -> {
                    val radius = obs.width * 0.45f * ppm
                    fillPaint.color = Color.argb(60, 239, 68, 68)
                    canvas.drawCircle(sx, sy, radius * 1.25f, fillPaint)
                    canvas.save()
                    canvas.rotate(Math.toDegrees(obs.rotationRad.toDouble()).toFloat(), sx, sy)
                    fillPaint.color = 0xFFCBD5E1.toInt()
                    val teeth = 10
                    for (t in 0 until teeth) {
                        val a = t * (2f * PI.toFloat() / teeth)
                        val tx = sx + cos(a) * radius * 1.05f
                        val ty = sy + sin(a) * radius * 1.05f
                        canvas.drawCircle(tx, ty, radius * 0.20f, fillPaint)
                    }
                    fillPaint.color = 0xFF475569.toInt()
                    canvas.drawCircle(sx, sy, radius * 0.84f, fillPaint)
                    fillPaint.color = 0xFFEF4444.toInt()
                    canvas.drawCircle(sx, sy, radius * 0.34f, fillPaint)
                    canvas.restore()
                }
                ObstacleType.BOOST_PAD -> {
                    rectF.set(sx - hw, sy - hh, sx + hw, sy + hh)
                    fillPaint.color = 0xFF00E5FF.toInt()
                    canvas.drawRoundRect(rectF, 6f, 6f, fillPaint)
                    strokePaint.color = 0xFF091430.toInt()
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
                    fillPaint.color = 0xFFFF6B1A.toInt()
                    canvas.drawRoundRect(rectF, 8f, 8f, fillPaint)
                    strokePaint.color = 0xFFFFD13B.toInt()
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
            fillPaint.color = 0xFFFFD13B.toInt()
            canvas.drawOval(rectF, fillPaint)
            strokePaint.color = 0xFFD97706.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawOval(rectF, strokePaint)

            if (spinScale > 0.55f) {
                fillPaint.color = 0xFFFEF08A.toInt()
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

        strokePaint.color = 0xFFF8FAFC.toInt()
        strokePaint.strokeWidth = 8f
        canvas.drawLine(sx, baseSy, sx, baseSy - archH, strokePaint)

        val flagW = camera.pixelsPerMeter * 2.2f
        val flagH = camera.pixelsPerMeter * 1.15f
        val cols = 4
        val rows = 2
        val cw = flagW / cols
        val ch = flagH / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val wave = sin(timeSec * 6f + c * 0.9f) * 3f
                fillPaint.color = if ((r + c) % 2 == 0) Color.WHITE else 0xFF0F172A.toInt()
                canvas.drawRect(
                    sx + c * cw,
                    baseSy - archH + r * ch + wave,
                    sx + (c + 1) * cw,
                    baseSy - archH + (r + 1) * ch + wave,
                    fillPaint,
                )
            }
        }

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

        val rimColor = CustomizationCatalog.rimById(bike.customization.rimColorId).colorInt
        drawStyledWheel(
            canvas = canvas,
            cx = rearSx,
            cy = rearSy,
            radiusPx = bike.rearWheel.radius * ppm,
            spinRad = bike.rearWheel.spinAngleRad,
            rimColor = rimColor,
            accentColor = bike.accentColor,
            spokeStyle = bike.spec.spokeStyle,
        )
        drawStyledWheel(
            canvas = canvas,
            cx = frontSx,
            cy = frontSy,
            radiusPx = bike.frontWheel.radius * ppm,
            spinRad = bike.frontWheel.spinAngleRad,
            rimColor = rimColor,
            accentColor = bike.accentColor,
            spokeStyle = bike.spec.spokeStyle,
        )

        canvas.save()
        canvas.translate(chassisSx, chassisSy)
        canvas.rotate(-Math.toDegrees(bike.angleRad.toDouble()).toFloat())
        drawMotorcycleBodyAndRider(
            canvas = canvas,
            ppm = ppm,
            spec = bike.spec,
            customization = bike.customization,
            riderLean = bike.riderLean,
            throttle = bike.throttleAmount,
            isCrashed = bike.isCrashed,
            rearSusp = bike.rearWheel.suspensionCompression,
            frontSusp = bike.frontWheel.suspensionCompression,
        )
        canvas.restore()
    }

    fun drawStyledWheel(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radiusPx: Float,
        spinRad: Float,
        rimColor: Int,
        accentColor: Int,
        spokeStyle: WheelSpokeStyle,
    ) {
        // Tire sidewall & tread
        fillPaint.color = 0xFF090D16.toInt()
        canvas.drawCircle(cx, cy, radiusPx, fillPaint)
        strokePaint.color = 0xFF1E293B.toInt()
        strokePaint.strokeWidth = radiusPx * 0.24f
        canvas.drawCircle(cx, cy, radiusPx * 0.85f, strokePaint)

        // Brake rotor disc
        strokePaint.color = 0xFF64748B.toInt()
        strokePaint.strokeWidth = radiusPx * 0.11f
        canvas.drawCircle(cx, cy, radiusPx * 0.40f, strokePaint)

        // Rim outer ring
        strokePaint.color = rimColor
        strokePaint.strokeWidth = radiusPx * 0.14f
        canvas.drawCircle(cx, cy, radiusPx * 0.62f, strokePaint)

        // Distinct spoke geometry per bike model
        strokePaint.color = rimColor
        strokePaint.strokeWidth = (radiusPx * 0.085f).coerceAtLeast(1.8f)
        val rOuter = radiusPx * 0.60f
        when (spokeStyle) {
            WheelSpokeStyle.FIVE_SPOKE -> {
                for (i in 0 until 5) {
                    val a = spinRad + i * (2f * PI.toFloat() / 5f)
                    canvas.drawLine(cx, cy, cx + cos(a) * rOuter, cy + sin(a) * rOuter, strokePaint)
                }
            }
            WheelSpokeStyle.Y_SPOKE -> {
                for (i in 0 until 5) {
                    val a = spinRad + i * (2f * PI.toFloat() / 5f)
                    val mx = cx + cos(a) * rOuter * 0.45f
                    val my = cy + sin(a) * rOuter * 0.45f
                    canvas.drawLine(cx, cy, mx, my, strokePaint)
                    canvas.drawLine(mx, my, cx + cos(a + 0.18f) * rOuter, cy + sin(a + 0.18f) * rOuter, strokePaint)
                    canvas.drawLine(mx, my, cx + cos(a - 0.18f) * rOuter, cy + sin(a - 0.18f) * rOuter, strokePaint)
                }
            }
            WheelSpokeStyle.TURBINE_BLADE -> {
                for (i in 0 until 6) {
                    val a = spinRad + i * (2f * PI.toFloat() / 6f)
                    val mx = cx + cos(a + 0.35f) * rOuter * 0.55f
                    val my = cy + sin(a + 0.35f) * rOuter * 0.55f
                    canvas.drawLine(cx, cy, mx, my, strokePaint)
                    canvas.drawLine(mx, my, cx + cos(a) * rOuter, cy + sin(a) * rOuter, strokePaint)
                }
            }
            WheelSpokeStyle.MULTI_SPOKE -> {
                for (i in 0 until 8) {
                    val a = spinRad + i * (2f * PI.toFloat() / 8f)
                    canvas.drawLine(cx, cy, cx + cos(a) * rOuter, cy + sin(a) * rOuter, strokePaint)
                }
            }
            WheelSpokeStyle.CARBON_SPLIT -> {
                strokePaint.strokeWidth = (radiusPx * 0.11f).coerceAtLeast(2.2f)
                for (i in 0 until 3) {
                    val a = spinRad + i * (2f * PI.toFloat() / 3f)
                    canvas.drawLine(cx, cy, cx + cos(a + 0.12f) * rOuter, cy + sin(a + 0.12f) * rOuter, strokePaint)
                    canvas.drawLine(cx, cy, cx + cos(a - 0.12f) * rOuter, cy + sin(a - 0.12f) * rOuter, strokePaint)
                }
            }
        }

        // Hub & brake caliper
        fillPaint.color = accentColor
        canvas.drawCircle(cx, cy, radiusPx * 0.18f, fillPaint)
    }

    fun drawMotorcycleBodyAndRider(
        canvas: Canvas,
        ppm: Float,
        spec: MotorcycleSpec,
        customization: BikeCustomization,
        riderLean: Float,
        throttle: Float,
        isCrashed: Boolean,
        rearSusp: Float = 0f,
        frontSusp: Float = 0f,
        showRider: Boolean = true,
    ) {
        val halfBase = spec.wheelBaseM * 0.5f * ppm
        val bodyColor = customization.bodyColor ?: spec.defaultPrimaryColor
        val skin = CustomizationCatalog.skinById(customization.skinId)
        val outfit = CustomizationCatalog.outfitById(customization.outfitId)
        val helmet = CustomizationCatalog.helmetById(customization.helmetId)
        val speedFx = CustomizationCatalog.speedEffectById(customization.speedEffectId)

        // Swingarm & inverted anodized front forks
        strokePaint.color = 0xFF64748B.toInt()
        strokePaint.strokeWidth = (ppm * 0.13f).coerceAtLeast(3.2f)
        canvas.drawLine(-halfBase, -rearSusp * ppm, -0.14f * ppm, -0.32f * ppm, strokePaint)

        strokePaint.color = spec.forkColor
        strokePaint.strokeWidth = (ppm * 0.11f).coerceAtLeast(3.0f)
        canvas.drawLine(halfBase, -frontSusp * ppm, 0.36f * ppm, -0.78f * ppm, strokePaint)

        // Exhaust flame matching SpeedEffectStyle
        if (throttle > 0.30f && !isCrashed) {
            val flameLen = (0.34f + throttle * 0.54f) * ppm
            fillPaint.color = speedFx.colorHex
            bikePath.reset()
            bikePath.moveTo(-0.80f * ppm, -0.26f * ppm)
            bikePath.lineTo(-0.80f * ppm - flameLen, -0.19f * ppm)
            bikePath.lineTo(-0.80f * ppm, -0.11f * ppm)
            bikePath.close()
            canvas.drawPath(bikePath, fillPaint)
        }

        // Titanium Exhaust pipe(s)
        strokePaint.color = 0xFF94A3B8.toInt()
        strokePaint.strokeWidth = (ppm * 0.11f).coerceAtLeast(3f)
        canvas.drawLine(-0.10f * ppm, -0.16f * ppm, -0.80f * ppm, -0.26f * ppm, strokePaint)
        if (spec.hasTwinExhaust) {
            canvas.drawLine(-0.14f * ppm, -0.24f * ppm, -0.76f * ppm, -0.36f * ppm, strokePaint)
        }

        // Engine block & radiator shroud
        fillPaint.color = 0xFF1E293B.toInt()
        rectF.set(-0.26f * ppm, -0.40f * ppm, 0.28f * ppm, -0.05f * ppm)
        canvas.drawRoundRect(rectF, 4f, 4f, fillPaint)

        // Optional exposed Trellis Frame (Super Duke, Streetfighter, Ninja H2)
        if (spec.hasTrellisFrame) {
            strokePaint.color = if (spec.style == BikeStyle.SUPERCHARGED_H2) 0xFF22C55E.toInt() else bodyColor
            strokePaint.strokeWidth = (ppm * 0.06f).coerceAtLeast(2f)
            canvas.drawLine(-0.34f * ppm, -0.46f * ppm, 0.24f * ppm, -0.60f * ppm, strokePaint)
            canvas.drawLine(-0.14f * ppm, -0.28f * ppm, 0.24f * ppm, -0.60f * ppm, strokePaint)
            canvas.drawLine(-0.34f * ppm, -0.46f * ppm, -0.04f * ppm, -0.26f * ppm, strokePaint)
        }

        // Fairing silhouette by BikeStyle
        fillPaint.color = if (skin == BodySkinStyle.CARBON_WEAVE) 0xFF111827.toInt() else bodyColor
        bikePath.reset()
        when (spec.style) {
            BikeStyle.HYPER_NAKED, BikeStyle.TRELLIS_BEAST -> {
                // Aggressive muscular streetfighter tank + minimal tail
                bikePath.moveTo(-0.74f * ppm, -0.58f * ppm)
                bikePath.lineTo(-0.22f * ppm, -0.52f * ppm)
                bikePath.lineTo(0.08f * ppm, -0.72f * ppm)
                bikePath.lineTo(0.46f * ppm, -0.68f * ppm)
                bikePath.lineTo(0.62f * ppm, -0.48f * ppm)
                bikePath.lineTo(0.28f * ppm, -0.34f * ppm)
                bikePath.lineTo(-0.46f * ppm, -0.36f * ppm)
            }
            BikeStyle.HYPERSPORT_HAYABUSA -> {
                // Sleek long aerodynamic falcon nose & tail hump
                bikePath.moveTo(-0.84f * ppm, -0.50f * ppm)
                bikePath.lineTo(-0.15f * ppm, -0.58f * ppm)
                bikePath.lineTo(0.22f * ppm, -0.74f * ppm)
                bikePath.lineTo(0.92f * ppm, -0.42f * ppm)
                bikePath.lineTo(0.44f * ppm, -0.20f * ppm)
                bikePath.lineTo(-0.56f * ppm, -0.26f * ppm)
            }
            BikeStyle.SUPERCHARGED_H2, BikeStyle.M_CARBON_GP -> {
                // Sharp sculpted carbon-race aero fairing
                bikePath.moveTo(-0.80f * ppm, -0.56f * ppm)
                bikePath.lineTo(-0.18f * ppm, -0.54f * ppm)
                bikePath.lineTo(0.18f * ppm, -0.75f * ppm)
                bikePath.lineTo(0.86f * ppm, -0.48f * ppm)
                bikePath.lineTo(0.42f * ppm, -0.20f * ppm)
                bikePath.lineTo(-0.52f * ppm, -0.28f * ppm)
            }
            else -> {
                // Superbike Aero / Italian V4 / WSBK Race
                bikePath.moveTo(-0.78f * ppm, -0.54f * ppm)
                bikePath.lineTo(-0.16f * ppm, -0.54f * ppm)
                bikePath.lineTo(0.22f * ppm, -0.74f * ppm)
                bikePath.lineTo(0.84f * ppm, -0.46f * ppm)
                bikePath.lineTo(0.38f * ppm, -0.20f * ppm)
                bikePath.lineTo(-0.50f * ppm, -0.28f * ppm)
            }
        }
        bikePath.close()
        canvas.drawPath(bikePath, fillPaint)

        // Skin overlays (Stripes, Carbon weave lines, Cyber camo, Gold Apex)
        when (skin) {
            BodySkinStyle.FACTORY -> {
                strokePaint.color = spec.defaultAccentColor
                strokePaint.strokeWidth = (ppm * 0.065f).coerceAtLeast(2f)
                canvas.drawLine(-0.44f * ppm, -0.44f * ppm, 0.48f * ppm, -0.56f * ppm, strokePaint)
            }
            BodySkinStyle.RACING_STRIPES -> {
                strokePaint.color = 0xFFF8FAFC.toInt()
                strokePaint.strokeWidth = (ppm * 0.075f).coerceAtLeast(2.2f)
                canvas.drawLine(-0.52f * ppm, -0.46f * ppm, 0.62f * ppm, -0.52f * ppm, strokePaint)
                strokePaint.color = spec.defaultAccentColor
                canvas.drawLine(-0.46f * ppm, -0.36f * ppm, 0.56f * ppm, -0.42f * ppm, strokePaint)
            }
            BodySkinStyle.CARBON_WEAVE -> {
                strokePaint.color = bodyColor
                strokePaint.strokeWidth = (ppm * 0.06f).coerceAtLeast(2f)
                canvas.drawPath(bikePath, strokePaint)
            }
            BodySkinStyle.CYBER_CAMO -> {
                fillPaint.color = 0xFF00E5FF.toInt()
                canvas.drawRect(-0.22f * ppm, -0.54f * ppm, 0.06f * ppm, -0.42f * ppm, fillPaint)
                fillPaint.color = 0xFFEC4899.toInt()
                canvas.drawRect(0.20f * ppm, -0.60f * ppm, 0.44f * ppm, -0.46f * ppm, fillPaint)
            }
            BodySkinStyle.GOLD_APEX -> {
                strokePaint.color = 0xFFFFD13B.toInt()
                strokePaint.strokeWidth = (ppm * 0.07f).coerceAtLeast(2.2f)
                canvas.drawPath(bikePath, strokePaint)
            }
        }

        // Aero winglets
        if (spec.hasAeroWinglets) {
            fillPaint.color = spec.defaultAccentColor
            bikePath.reset()
            bikePath.moveTo(0.42f * ppm, -0.52f * ppm)
            bikePath.lineTo(0.70f * ppm, -0.60f * ppm)
            bikePath.lineTo(0.56f * ppm, -0.44f * ppm)
            bikePath.close()
            canvas.drawPath(bikePath, fillPaint)
        }

        // LED Headlight & Windscreen
        fillPaint.color = 0xFFE0F2FE.toInt()
        canvas.drawCircle(0.76f * ppm, -0.48f * ppm, 0.08f * ppm, fillPaint)
        strokePaint.color = 0xFF94A3B8.toInt()
        strokePaint.strokeWidth = (ppm * 0.06f).coerceAtLeast(2f)
        canvas.drawLine(0.38f * ppm, -0.74f * ppm, 0.58f * ppm, -0.84f * ppm, strokePaint)

        // Clip-on Handlebars & Seat
        strokePaint.color = 0xFFE2E8F0.toInt()
        strokePaint.strokeWidth = (ppm * 0.065f).coerceAtLeast(2f)
        canvas.drawLine(0.30f * ppm, -0.72f * ppm, 0.22f * ppm, -0.90f * ppm, strokePaint)
        fillPaint.color = 0xFF090D16.toInt()
        rectF.set(-0.46f * ppm, -0.57f * ppm, 0.06f * ppm, -0.46f * ppm)
        canvas.drawRoundRect(rectF, 4f, 4f, fillPaint)

        // Rider with customizable Outfit & Helmet
        if (showRider && !isCrashed) {
            canvas.save()
            canvas.translate(-0.18f * ppm, -0.53f * ppm)
            canvas.rotate(Math.toDegrees(riderLean.toDouble()).toFloat())

            // Racing pants & boots
            strokePaint.color = outfit.colorInt
            strokePaint.strokeWidth = (ppm * 0.14f).coerceAtLeast(3.5f)
            canvas.drawLine(0f, 0f, 0.14f * ppm, 0.28f * ppm, strokePaint)

            // Racing jacket torso + accent stripe
            strokePaint.color = outfit.colorInt
            strokePaint.strokeWidth = (ppm * 0.18f).coerceAtLeast(4.5f)
            canvas.drawLine(0f, 0f, 0.20f * ppm, -0.35f * ppm, strokePaint)
            strokePaint.color = outfit.secondaryColorInt
            strokePaint.strokeWidth = (ppm * 0.06f).coerceAtLeast(2f)
            canvas.drawLine(0.03f * ppm, -0.04f * ppm, 0.18f * ppm, -0.32f * ppm, strokePaint)

            // Arm gripping handlebar
            strokePaint.color = outfit.secondaryColorInt
            strokePaint.strokeWidth = (ppm * 0.10f).coerceAtLeast(2.8f)
            canvas.drawLine(0.18f * ppm, -0.29f * ppm, 0.42f * ppm, -0.34f * ppm, strokePaint)

            // Custom Helmet & Tinted Visor
            val hx = 0.24f * ppm
            val hy = -0.51f * ppm
            fillPaint.color = helmet.colorInt
            canvas.drawCircle(hx, hy, 0.19f * ppm, fillPaint)
            fillPaint.color = helmet.secondaryColorInt
            rectF.set(hx + 0.02f * ppm, hy - 0.08f * ppm, hx + 0.19f * ppm, hy + 0.04f * ppm)
            canvas.drawRoundRect(rectF, 3f, 3f, fillPaint)
            canvas.restore()
        }
    }
}
