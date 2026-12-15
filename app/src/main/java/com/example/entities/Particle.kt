package com.example.entities

import android.graphics.Color

enum class ParticleKind {
    DUST,
    SPARK,
    COIN_BURST,
    EXHAUST,
    CONFETTI,
    CRASH_DEBRIS
}

class Particle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var size: Float = 0.1f
    var life: Float = 0f
    var maxLife: Float = 1f
    var color: Int = Color.WHITE
    var kind: ParticleKind = ParticleKind.DUST
    var rotation: Float = 0f
    var rotSpeed: Float = 0f
}

class ParticlePool(private val capacity: Int = 220) {
    val items = Array(capacity) { Particle() }
    private var cursor = 0

    fun clear() {
        for (p in items) p.active = false
    }

    fun spawn(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        size: Float,
        life: Float,
        color: Int,
        kind: ParticleKind,
        rotSpeed: Float = 0f,
    ) {
        // Find an inactive slot or overwrite oldest at cursor
        var idx = cursor
        for (i in 0 until capacity) {
            val probe = (cursor + i) % capacity
            if (!items[probe].active) {
                idx = probe
                break
            }
        }
        cursor = (idx + 1) % capacity
        val p = items[idx]
        p.active = true
        p.x = x
        p.y = y
        p.vx = vx
        p.vy = vy
        p.size = size
        p.life = life
        p.maxLife = life.coerceAtLeast(0.05f)
        p.color = color
        p.kind = kind
        p.rotation = 0f
        p.rotSpeed = rotSpeed
    }

    fun update(dt: Float) {
        for (p in items) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rotation += p.rotSpeed * dt
            when (p.kind) {
                ParticleKind.DUST, ParticleKind.EXHAUST -> {
                    p.vx *= (1f - 2.2f * dt).coerceAtLeast(0f)
                    p.vy += 1.2f * dt
                }
                ParticleKind.SPARK, ParticleKind.CRASH_DEBRIS -> {
                    p.vy -= 18f * dt
                }
                ParticleKind.COIN_BURST -> {
                    p.vy -= 6f * dt
                }
                ParticleKind.CONFETTI -> {
                    p.vy -= 7.5f * dt
                    p.vx *= (1f - 0.6f * dt).coerceAtLeast(0f)
                }
            }
        }
    }
}

class FloatingPopup {
    var active: Boolean = false
    var text: String = ""
    var subText: String = ""
    var color: Int = Color.YELLOW
    var life: Float = 0f
    var maxLife: Float = 1.4f
    var worldX: Float = 0f
    var worldY: Float = 0f
}

class PopupPool(private val capacity: Int = 12) {
    val items = Array(capacity) { FloatingPopup() }
    private var cursor = 0

    fun clear() {
        for (p in items) p.active = false
    }

    fun spawn(text: String, subText: String, color: Int, worldX: Float, worldY: Float, duration: Float = 1.45f) {
        val p = items[cursor]
        cursor = (cursor + 1) % capacity
        p.active = true
        p.text = text
        p.subText = subText
        p.color = color
        p.life = duration
        p.maxLife = duration
        p.worldX = worldX
        p.worldY = worldY
    }

    fun update(dt: Float) {
        for (p in items) {
            if (!p.active) continue
            p.life -= dt
            p.worldY += 1.1f * dt
            if (p.life <= 0f) p.active = false
        }
    }
}
