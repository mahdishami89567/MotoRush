package com.example.game

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/**
 * Custom Native Android Canvas View for 60 FPS MotoRush gameplay.
 * Supports multi-touch:
 * - Hold right side of screen -> Accelerate
 * - Hold left side of screen -> Brake
 * - Drag vertically on screen -> Optional gesture air rotation (in addition to dedicated Compose tilt buttons)
 */
class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var engine: GameEngine? = null
    private var lastRender=0L
    private val gameLoop = GameLoop(
        onTick = { dt -> engine?.stepFrame(dt) },
        onInvalidate = {
            val now=android.os.SystemClock.elapsedRealtime()
            val interval=if(engine?.graphicsQuality==0) 32L else 15L
            if(now-lastRender>=interval){lastRender=now;invalidate()}
        },
    )

    private var dragPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var dragStartY: Float = 0f

    fun startLoop() {
        gameLoop.start()
    }

    fun stopLoop() {
        gameLoop.stop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gameLoop.start()
    }

    override fun onDetachedFromWindow() {
        gameLoop.stop()
        engine?.clearControls()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        dragPointerId = MotionEvent.INVALID_POINTER_ID
        engine?.updateViewport(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        engine?.draw(canvas, width, height)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val eng = engine ?: return false
        val w = width.coerceAtLeast(1)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                if (dragPointerId == MotionEvent.INVALID_POINTER_ID) {
                    dragPointerId = event.getPointerId(idx)
                    dragStartY = event.getY(idx)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val dragIdx = event.findPointerIndex(dragPointerId)
                if (dragIdx != -1) {
                    val dy = dragStartY - event.getY(dragIdx)
                    // Vertical swipe up -> backflip (+), swipe down -> frontflip (-)
                    eng.dragTiltInput = if (abs(dy) > 28f) {
                        (dy / 110f).coerceIn(-1f, 1f)
                    } else {
                        0f
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val upId = event.getPointerId(event.actionIndex)
                if (upId == dragPointerId) {
                    dragPointerId = MotionEvent.INVALID_POINTER_ID
                    eng.dragTiltInput = 0f
                }
            }
        }

        // Recompute active left/right screen holds across all active pointers
        var rightHeld = false
        var leftHeld = false
        val upIndex = if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_POINTER_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) event.actionIndex else -1

        if (event.actionMasked != MotionEvent.ACTION_CANCEL) {
            for (i in 0 until event.pointerCount) {
                if (i == upIndex) continue
                val px = event.getX(i)
                if (px >= w * 0.5f) {
                    rightHeld = true
                } else {
                    leftHeld = true
                }
            }
        }
        eng.touchThrottleHeld = rightHeld
        eng.touchBrakeHeld = leftHeld
        return true
    }
}
