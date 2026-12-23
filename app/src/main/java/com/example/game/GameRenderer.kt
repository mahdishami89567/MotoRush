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
        terrain: com.example.physics.TerrainPhysics, ride: Ride, rivals: List<Motorcycle>,
        ghost: Motorcycle, boosting: Boolean,
    ) {
        if (width <= 0 || height <= 0) return
        val env = level.environment

        drawSkyAndAtmosphere(canvas, width, height, env, camera, elapsedTimeSec, graphicsQuality)
        drawParallaxLayers(canvas, width, height, env, camera, graphicsQuality)
        val zone = if (level.levelNumber>=31) (level.levelNumber-31)%5 else -1
        val dark = backdrop(canvas,width,height,camera,zone,elapsedTimeSec)
        drawTerrainAndPlatforms(canvas, width, height, level, camera, graphicsQuality)
        drawFinishArch(canvas, height, level.finishX, camera, level, elapsedTimeSec)
        drawObstacles(canvas, height, obstacles, camera, elapsedTimeSec)
        drawCoins(canvas, width, height, coins, camera, elapsedTimeSec, graphicsQuality)
        drawParticles(canvas, height, particles, camera)
        drawSpeedWindLines(canvas, width, height, bike, elapsedTimeSec, graphicsQuality)
        if (zone == 3) traffic(canvas,camera,terrain,level,elapsedTimeSec,width,height)
        if (ride==Ride.RACE || ride==Ride.CHASE || ride==Ride.DUEL) {
            for (i in 0 until (if (ride == Ride.RACE) 3 else 1)) {
                val r = if (ride == Ride.RACE) rivals[i] else ghost
                val x = camera.toScreenX(r.x,width)
                val y = camera.toScreenY(r.y,height)
                val ppm = camera.pixelsPerMeter
                if (x < -ppm*2 || x>width+ppm*2) continue
                canvas.save()
                canvas.translate(0f,-ppm*(0.18f+i*0.19f))
                canvas.scale(0.82f,0.82f,x,y)
                drawWorldMotorcycle(canvas,width,height,r,camera)
                if (ride == Ride.CHASE) {
                    fillPaint.color=if ((elapsedTimeSec*7).toInt()%2==0) Color.RED else Color.BLUE
                    canvas.drawCircle(x-ppm*0.7f,y-ppm*0.74f,ppm*0.14f,fillPaint)
                }
                canvas.restore()
            }
        }
        val p = camera.pixelsPerMeter
        canvas.save()
        canvas.translate(camera.toScreenX(bike.x,width),camera.toScreenY(bike.y,height))
        canvas.rotate(-bike.angleRad*57.29578f)
        if (dark && !bike.isCrashed) {
            scenery.rewind()
            scenery.moveTo(p*0.7f,-p*0.57f)
            scenery.lineTo(p*4,-p*0.98f)
            scenery.lineTo(p*4,p*0.25f)
            scenery.close()
            fillPaint.color=0x4CFFF4B3
            canvas.drawPath(scenery,fillPaint)
        }
        if (boosting) {
            strokePaint.color=0xBB34FBFF.toInt()
            strokePaint.strokeWidth=p*0.05f
            for (i in 1..3) canvas.drawLine(-p*0.8f,-p*i*0.15f,-p*(1.8f+i*0.3f),-p*i*0.15f,strokePaint)
        }
        canvas.restore()
        drawWorldMotorcycle(canvas, width, height, bike, camera)
        drawPopups(canvas, height, popups, camera)
        val wet=RoadConditions.rain(level.levelNumber,elapsedTimeSec)
        if(wet>0.05f) weather(canvas,width,height,elapsedTimeSec,wet,graphicsQuality)
    }

    private fun backdrop(c: Canvas, w: Int, h: Int, cam: GameCamera, zone: Int, time: Float): Boolean {
        val night = if (zone == 4) 1f else (0.5f - 0.5f*cos(time*0.14f))
        c.drawColor(Color.argb((night*154).toInt(),8,13,47))
        val u = minOf(w,h)/360f
        val horizon = h*0.61f
        val scroll = cam.worldX * 3f
        fun block(x:Float,y:Float,ww:Float,hh:Float,color:Int) {
            fillPaint.color=color
            c.drawRect(x,y,x+ww,y+hh,fillPaint)
        }
        if (zone == 0 || zone == 3 || zone == 4) {
            for (i in 0..(w/(26*u)).toInt()+2) {
                val x = (26*i - scroll%26f)*u
                val n = (i + (scroll/26).toInt()) and 31
                val y = horizon - (48 + (n*41)%61)*u
                block(x,y,24*u,horizon-y,0xFF273651.toInt())
                for (j in 1..6) block(x+4*u,y+6*j*u,if (j%2==0) 14*u else 7*u,1.4f*u,0xAAFFDC87.toInt())
            }
            if (zone == 0) {
                val x = w*0.69f - (scroll*0.38f)%(w*0.58f)
                val y = horizon-152*u
                block(x-4*u,y,8*u,158*u,0xFFB1BCD2.toInt())
                block(x-u,y-63*u,2*u,68*u,0xFFD8E7F1.toInt())
                fillPaint.color=0xFFECE4CB.toInt()
                c.drawOval(x-18*u,y-12*u,x+18*u,y+10*u,fillPaint)
                block(x-18*u,y-6*u,36*u,4*u,0xFF283458.toInt())
                fillPaint.color=0xFFFF5555.toInt()
                c.drawCircle(x,y-63*u,2*u,fillPaint)
            }
        } else if (zone==1 || zone==2) {
            for (i in 0..(w/(28*u)).toInt()+2) {
                val x=(28*i-scroll%28f)*u
                if (zone==1) {
                    val top=horizon-(42+((i+(scroll/28).toInt())*7)%32)*u
                    scenery.rewind()
                    scenery.moveTo(x,top)
                    scenery.lineTo(x+22*u,horizon)
                    scenery.lineTo(x-22*u,horizon)
                    scenery.close()
                    fillPaint.color=0xFF155444.toInt()
                    c.drawPath(scenery,fillPaint)
                } else {
                    fillPaint.color=0xFFDA8246.toInt()
                    c.drawOval(x-48*u,horizon-(32+(i%4)*9)*u,x+86*u,horizon+25*u,fillPaint)
                }
            }
        }
        return night>0.45f
    }
    private val scenery = Path()
    private fun weather(c:Canvas,w:Int,h:Int,time:Float,wet:Float,quality:Int) {
        val u=minOf(w,h)/360f
        c.drawColor(Color.argb((wet*24).toInt(),44,79,110))
        strokePaint.color=Color.argb((wet*150).toInt(),190,227,255)
        strokePaint.strokeWidth=1.2f*u
        val count=((if(quality==0) 28 else if(quality==1) 55 else 90)*wet).toInt()
        for(i in 0..count){
            val x=(i*317f+time*90*u)%w
            val y=(i*193f+time*340*u)%h
            c.drawLine(x,y,x-5*u,y+15*u,strokePaint)
        }
    }
    private fun traffic(c: Canvas, cam: GameCamera, terrain: com.example.physics.TerrainPhysics, level:LevelDefinition,time:Float, w:Int,h:Int) {
        val ppm=cam.pixelsPerMeter
        for (car in RoadConditions.cars(level,time,cam.worldX)) {
            val x=cam.toScreenX(car.x,w)
            val y=cam.toScreenY(terrain.sampleTerrainOnly(car.x).y,h)
            if(x < -2*ppm || x>w+2*ppm)continue
            fillPaint.color=0x55000000
            c.drawOval(x-1.3f*ppm,y-0.08f*ppm,x+1.3f*ppm,y+0.10f*ppm,fillPaint)
            fillPaint.color=car.color
            c.drawRoundRect(x-1.15f*ppm,y-0.72f*ppm,x+1.15f*ppm,y-0.22f*ppm,ppm*0.12f,ppm*0.12f,fillPaint)
            c.drawRoundRect(x-0.64f*ppm,y-1.02f*ppm,x+0.55f*ppm,y-0.45f*ppm,ppm*0.14f,ppm*0.14f,fillPaint)
            fillPaint.color=0xFF243543.toInt()
            c.drawRoundRect(x-0.54f*ppm,y-0.96f*ppm,x+0.45f*ppm,y-0.72f*ppm,ppm*0.06f,ppm*0.06f,fillPaint)
            fillPaint.color=0xFF101820.toInt()
            c.drawCircle(x-0.68f*ppm,y-0.20f*ppm,0.21f*ppm,fillPaint)
            c.drawCircle(x+0.68f*ppm,y-0.20f*ppm,0.21f*ppm,fillPaint)
            fillPaint.color=0xFFFF5046.toInt()
            c.drawRoundRect(x-1.15f*ppm,y-0.64f*ppm,x-0.94f*ppm,y-0.51f*ppm,ppm*0.03f,ppm*0.03f,fillPaint)
            fillPaint.color=0xFFFFF0AD.toInt()
            c.drawRoundRect(x+0.94f*ppm,y-0.64f*ppm,x+1.15f*ppm,y-0.51f*ppm,ppm*0.03f,ppm*0.03f,fillPaint)
        }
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

        strokePaint.strokeWidth = radiusPx * 0.035f
        strokePaint.color = accentColor
        canvas.drawCircle(cx, cy, radiusPx * 0.74f, strokePaint)
        strokePaint.color = 0xFFB4C7DB.toInt()
        canvas.drawCircle(cx, cy, radiusPx * 0.97f, strokePaint)
        fillPaint.color = 0xFF101722.toInt()
        for (i in 0..9) {
            val a = spinRad + i * 0.6283185f
            canvas.drawCircle(cx + cos(a) * radiusPx * 0.4f, cy + sin(a) * radiusPx * 0.4f, radiusPx * 0.034f, fillPaint)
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
        val bodyColor = customization.bodyColor ?: spec.defaultPrimaryColor
        val skin = CustomizationCatalog.skinById(customization.skinId)
        val outfit = CustomizationCatalog.outfitById(customization.outfitId)
        val helmet = CustomizationCatalog.helmetById(customization.helmetId)
        val speedFx = CustomizationCatalog.speedEffectById(customization.speedEffectId)

        // Design space: 100 units per metre. The hubs follow the physics suspension.
        canvas.save()
        canvas.scale(ppm / 100f, ppm / 100f)
        val axle = spec.wheelBaseM * 50f
        val ry = -rearSusp * 100f
        val fy = -frontSusp * 100f
        val ink = 0xFF090F1B.toInt()
        val steel = 0xFF8092A9.toInt()
        val chrome = 0xFFE0EDF5.toInt()
        val accent = if (skin == BodySkinStyle.GOLD_APEX) 0xFFFFCF46.toInt() else spec.defaultAccentColor
        val paint = if (skin == BodySkinStyle.CARBON_WEAVE) 0xFF273446.toInt() else bodyColor
        val cross = spec.style == BikeStyle.MOTOCROSS
        val electric = spec.style == BikeStyle.ELECTRIC
        fun panel(d: String, color: Int, edge: Float = 0f) {
            val shape = outlines.getOrPut(d) { androidx.core.graphics.PathParser.createPathFromPathData(d)!! }
            if (edge > 0f) {
                strokePaint.color = ink
                strokePaint.strokeWidth = edge
                canvas.drawPath(shape, strokePaint)
            }
            fillPaint.color = color
            canvas.drawPath(shape, fillPaint)
        }
        fun rod(x: Float, y: Float, u: Float, v: Float, width: Float, color: Int) {
            strokePaint.strokeWidth = width
            strokePaint.color = color
            canvas.drawLine(x, y, u, v, strokePaint)
        }
        fun disc(x: Float, y: Float, r: Float, color: Int) {
            fillPaint.color = color
            canvas.drawCircle(x, y, r, fillPaint)
        }

        // Braced swingarm, chain, stanchions and lower fork tubes.
        rod(-axle, ry, -16f, -23f, 13f, ink)
        rod(-axle, ry, -16f, -23f, 8f, steel)
        rod(-axle, ry + 6f, -18f, -8f, 3f, ink)
        rod(-axle, ry + 6f, -18f, -8f, 1f, chrome)
        rod(axle, fy, 40f, -78f, 12f, ink)
        rod(axle, fy, 40f, -78f, 7f, chrome)
        rod(61f, -38f, 40f, -78f, 9f, spec.forkColor)
        rod(63f, -39f, 43f, -78f, 2f, 0x90FFFFFF.toInt())
        disc(axle, fy, 4f, ink)
        disc(-axle, ry, 4f, ink)
        disc(axle, fy, 2f, chrome)
        disc(-axle, ry, 2f, chrome)
        if (!cross) {
            canvas.save()
            canvas.translate(axle - 83f, fy)
            panel("M45 -17 Q65 -62 110 -32 Q74 -39 58 -14 Z", paint, 3f)
            panel("M54 -27 Q78 -49 102 -34 Q80 -41 54 -27", 0x77FFFFFF)
            canvas.restore()
        }
        panel("M-46 -47 L26 -63 43 -44 30 -1 16 9 -23 5 -33 -23 Z", 0xFF253042.toInt(), 5f)
        for (i in 0..4) rod(5f, -35f + i * 5f, 28f, -35f + i * 5f, 2f, steel)
        disc(-6f,-15f,18f,ink)
        disc(-6f,-15f,15f,steel)
        disc(-6f,-15f,13f,0xFF384A60.toInt())
        disc(-6f,-15f,7f,ink)
        disc(-6f,-15f,4f,chrome)
        if (spec.hasTrellisFrame || cross) {
            rod(-45f,-48f,-16f,-17f,5f,accent)
            rod(-16f,-17f,31f,-55f,5f,accent)
            rod(-16f,-17f,-8f,-53f,4f,accent)
        }
        if (!electric) {
            panel("M24 -26 Q50 8 15 11 L-32 6 -76 -11 -71 -21 -25 -3 Q47 12 20 -22 Z", steel, 3f)
            panel("M-81 -31 L-37 -15 -30 -4 -43 -2 -82 -17 Z", ink, 3f)
            panel("M-78 -29 L-39 -14 -34 -8 -77 -20 Z", chrome)
            if (spec.hasTwinExhaust) rod(-74f,-36f,-39f,-24f,7f,steel)
        }
        if (throttle > 0.30f && !isCrashed) {
            canvas.save()
            canvas.translate(-81f, if (electric) -48f else -24f)
            canvas.scale(throttle, 1f)
            panel("M0 -5 L-56 -12 -36 -5 -64 -4 -8 4 0 3Z",speedFx.colorHex)
            panel("M0 -3 L-35 -7 0 2Z",chrome)
            canvas.restore()
        }
        // Separate tail, fuel tank and nose profiles for each chassis family.
        when (spec.style) {
            BikeStyle.MOTOCROSS -> {
                panel("M-113 -63 L-55 -58 2 -61 44 -75 38 -37 6 -29 -14 -42 -62 -41 Z",paint,4f)
                panel("M-74 -53 L-20 -51 -34 -28 -60 -33 Z",accent,3f)
                panel("M-53 -49 L-39 -48 -42 -44 -53 -34 -56 -35 -47 -45 -54 -45 Z",ink)
                panel("M42 -58 Q79 -73 116 -55 L65 -54 48 -46Z",paint,3f)
                panel("M36 -84 L61 -83 68 -58 48 -58 Z",accent,4f)
                panel("M-4 -57 L41 -71 28 -28 19 -45Z",accent)
            }
            BikeStyle.CAFE_RACER -> {
                panel("M-97 -48 Q-94 -71 -60 -63 L-30 -54 10 -53 6 -41 -78 -43 Z",paint,4f)
                panel("M-21 -53 Q-6 -90 31 -78 Q52 -69 35 -47 Q24 -37 -11 -43 Z",paint,4f)
                panel("M-13 -60 Q3 -83 32 -74 L35 -70 Q9 -76 -13 -60",0x77FFFFFF)
                panel("M-71 -43 L-26 -45 -37 -20 -57 -23 Z",accent,3f)
                disc(59f,-65f,16f,ink)
                disc(61f,-65f,13f,accent)
                disc(64f,-65f,10f,0xFFFFF8D8.toInt())
                rod(29f,-79f,37f,-97f,3f,steel)
                disc(37f,-98f,6f,ink)
            }
            BikeStyle.ELECTRIC -> {
                panel("M-100 -64 L-21 -56 10 -80 53 -78 92 -58 51 -46 33 8 -19 8 -51 -37 Z",paint,5f)
                panel("M-34 -43 L47 -55 26 1 -12 1 Z",ink)
                panel("M-27 -39 L38 -48 22 -6 -9 -6 Z",0xFF304968.toInt())
                panel("M14 -43 L-6 -21 6 -21 0 -7 23 -31 11 -31Z",accent)
                panel("M-94 -61 L-25 -53 -36 -46Z M35 -68 L87 -58 52 -54Z",accent)
                panel("M37 -79 L22 -99 76 -72 85 -62Z",0xFF264365.toInt(),3f)
                rod(62f,-59f,84f,-58f,3f,chrome)
            }
            BikeStyle.HYPER_NAKED, BikeStyle.TRELLIS_BEAST -> {
                panel("M-95 -70 L-26 -55 -8 -44 -47 -37 -77 -48 Z",paint,4f)
                panel("M-27 -51 Q-4 -90 29 -77 L48 -59 31 -27 19 -42 -7 -37 Z",paint,4f)
                panel("M-13 -61 Q5 -81 28 -73 L38 -63 11 -68 Z",0x77FFFFFF)
                panel("M0 -51 L46 -63 27 -26 26 -49 Z",accent)
                panel("M38 -81 L74 -69 66 -44 49 -52 Z",paint,4f)
                panel("M49 -69 L72 -66 66 -54 Z",chrome)
                panel("M-21 1 L36 -4 26 12 -5 10Z",paint,3f)
            }
            else -> {
                panel("M-97 -72 L-36 -59 -7 -55 -30 -38 -63 -46Z",paint,4f)
                panel("M-17 -54 Q2 -89 37 -73 L55 -47 31 -23 -8 -37Z",paint,4f)
                panel("M34 -70 L22 -94 Q56 -92 85 -62Z",0xFF345874.toInt(),4f)
                panel("M29 -91 Q54 -89 77 -68 L61 -75Z",chrome)
                val shell = when (spec.style) {
                    BikeStyle.HYPERSPORT_HAYABUSA -> "M-37 -42 Q16 -105 100 -54 Q53 -49 38 -5 Q27 25 -27 8 L-39 -8 -4 -14Z"
                    BikeStyle.SUPERCHARGED_H2 -> "M-35 -43 L40 -76 105 -54 62 -42 33 16 -29 11 -43 -4 0 -9Z"
                    BikeStyle.M_CARBON_GP -> "M-30 -46 L54 -79 91 -63 80 -46 49 -35 25 8 -14 14 -47 -2 -7 -12Z"
                    BikeStyle.ITALIAN_V4 -> "M-42 -36 Q-16 -53 9 -56 Q45 -80 98 -52 L57 -47 63 -32 39 6 Q1 20 -36 4Z"
                    BikeStyle.WSBK_RACE -> "M-35 -52 L32 -73 100 -59 85 -43 52 -33 23 15 -17 15 -43 -1Z"
                    BikeStyle.SUPERBIKE_AERO -> "M-27 -40 L34 -80 102 -54 57 -43 40 -8 14 13 -29 12 -41 -1Z"
                    else -> "M-30 -43 L47 -72 Q69 -70 95 -52 L54 -44 30 10 -24 9 -38 -5 2 -11Z"
                }
                panel(shell,paint,4f)
                panel(when(spec.style){
                    BikeStyle.ITALIAN_V4 -> "M-30 -35 Q8 -54 54 -60 L78 -53 29 -41 48 -32 -7 -6Z"
                    BikeStyle.WSBK_RACE -> "M-24 -42 L54 -64 77 -55 8 -25 18 -14 -21 0Z"
                    BikeStyle.M_CARBON_GP -> "M-25 -38 L42 -64 57 -52 2 -21 23 -6 -14 5Z"
                    else -> "M-12 -43 L55 -63 23 -33 32 -29 -14 -8 4 -30Z"
                },accent)
                if(spec.style==BikeStyle.SUPERCHARGED_H2) { panel("M-8 -35 L28 -49 15 -17 -3 -9Z",ink);rod(-2f,-29f,20f,-39f,2f,chrome) }
                if(spec.style==BikeStyle.M_CARBON_GP) for(i in 0..4)rod(-20f+i*7f,-26f,-12f+i*7f,-18f,1.5f,steel)
                panel("M8 -41 L42 -54 28 -40 5 -32 Z M-23 4 L34 -17 27 6 Z",ink)
                panel("M55 -63 L87 -53 69 -52Z",chrome)
                if (spec.hasAeroWinglets) panel("M42 -54 L76 -49 36 -39Z",accent,3f)
            }
        }
        panel("M-73 -55 L-54 -61 -20 -56 -5 -61 -12 -49 -53 -49 Z",ink)
        rod(-55f,-58f,-25f,-54f,2f,steel)
        rod(-86f,if(cross) -55f else -60f,-76f,-56f,4f,0xFFFF3855.toInt())
        when (skin) {
            BodySkinStyle.RACING_STRIPES -> panel("M0 -66 L7 -68 24 -42 16 -41Z M11 -69 L15 -70 31 -45 27 -44Z",chrome)
            BodySkinStyle.CARBON_WEAVE -> for (i in 0..4) rod(i*5f,-63f,i*5f+6,-51f,2f,bodyColor)
            BodySkinStyle.CYBER_CAMO -> panel("M-7 -61 H13 V-54 H21 V-45 H7 V-52 H-7 Z",0xFFFF3789.toInt())
            BodySkinStyle.GOLD_APEX -> rod(-8f,-54f,32f,-64f,4f,accent)
            else -> Unit
        }
        rod(41f,-71f,26f,-88f,5f,steel)
        rod(21f,-88f,31f,-88f,5f,ink)
        if (isCrashed) {
            panel("M-10 -69 L13 -49 2 -47 23 -30 4 -36 7 -43 -12 -51Z",ink)
            rod(24f,-67f,11f,-56f,2f,chrome)
            rod(27f,-61f,17f,-53f,2f,steel)
        }
        if (showRider && !isCrashed) {
            val suit = outfit.colorInt
            val trim = outfit.secondaryColorInt
            // Feet remain on the pegs and hands on the grips during lean.
            panel("M-36 -54 Q-18 -62 9 -37 L5 -27 -25 -10 -32 -18 -11 -33 -37 -41 Z",suit,4f)
            panel("M-30 -23 L-18 -16 -12 -10 -13 -6 -36 -6 Z",ink,3f)
            rod(-32f,-11f,-18f,-9f,3f,chrome)
            disc(1f,-34f,6f,trim)
            canvas.save()
            canvas.translate(-26f,-55f)
            val lean = riderLean.coerceIn(-0.34f,0.34f)
            canvas.rotate(lean * 57.29578f)
            panel("M-11 0 Q-10 -25 9 -42 Q22 -53 33 -39 Q36 -29 17 -16 L9 1Z",suit,5f)
            panel("M-8 -7 Q-5 -29 16 -42 L22 -37 6 -18 3 -8Z",trim)
            panel("M-7 -17 L11 -14 9 -9 -9 -12Z",chrome)
            panel("M12 -51 Q8 -70 28 -72 Q48 -74 50 -53 L47 -37 31 -36 17 -40 Z",helmet.colorInt,4f)
            panel("M15 -57 Q20 -71 37 -67 L28 -61 Z",0x88FFFFFF.toInt())
            panel("M24 -56 L51 -58 49 -45 35 -45Z",ink,2f)
            panel("M28 -55 L49 -56 47 -52 34 -50Z",helmet.secondaryColorInt)
            disc(23f,-51f,3f,steel)
            canvas.restore()
            val sx = -26f + 22f*cos(lean) + 35f*sin(lean)
            val sy = -55f + 22f*sin(lean) - 35f*cos(lean)
            rod(sx,sy,7f,-73f,15f,ink)
            rod(sx,sy,7f,-73f,11f,suit)
            rod(7f,-73f,26f,-88f,12f,ink)
            rod(7f,-73f,24f,-86f,8f,trim)
            disc(26f,-88f,6f,ink)
            disc(sx,sy,5f,trim)
        }
        canvas.restore()
    }

    private val outlines = HashMap<String, Path>()
}
