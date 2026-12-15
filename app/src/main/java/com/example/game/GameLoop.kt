package com.example.game

import android.view.Choreographer

class GameLoop(
    private val onTick: (dtSec: Float) -> Unit,
    private val onInvalidate: () -> Unit,
) : Choreographer.FrameCallback {
    private var running = false
    private var lastFrameNanos = 0L

    fun start() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        lastFrameNanos = 0L
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.002f, 0.04f)
        }
        lastFrameNanos = frameTimeNanos
        onTick(dt)
        onInvalidate()
        if (running) {
            Choreographer.getInstance().postFrameCallback(this)
        }
    }
}
