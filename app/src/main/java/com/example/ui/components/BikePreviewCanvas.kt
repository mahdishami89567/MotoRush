package com.example.ui.components

import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import com.example.entities.MotorcycleSpec
import com.example.game.GameRenderer

@Composable
fun BikePreviewCanvas(
    spec: MotorcycleSpec,
    primaryColor: Int,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { GameRenderer() }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val strokePaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val ppm = (minOf(w / 3.4f, h / 2.2f)).coerceIn(28f, 90f)
        val cx = w * 0.50f
        val cy = h * 0.66f
        val native: AndroidCanvas = drawContext.canvas.nativeCanvas

        val halfBase = spec.wheelBaseM * 0.5f * ppm
        val wheelR = spec.wheelRadiusM * ppm

        fun drawPreviewWheel(wx: Float, wy: Float) {
            paint.color = android.graphics.Color.parseColor("#0F172A")
            native.drawCircle(wx, wy, wheelR, paint)
            strokePaint.color = android.graphics.Color.parseColor("#334155")
            strokePaint.strokeWidth = wheelR * 0.22f
            native.drawCircle(wx, wy, wheelR * 0.84f, strokePaint)
            strokePaint.color = primaryColor
            strokePaint.strokeWidth = wheelR * 0.15f
            native.drawCircle(wx, wy, wheelR * 0.55f, strokePaint)
            paint.color = spec.defaultAccentColor
            native.drawCircle(wx, wy, wheelR * 0.18f, paint)
        }

        drawPreviewWheel(cx - halfBase, cy)
        drawPreviewWheel(cx + halfBase, cy)

        native.save()
        native.translate(cx, cy)
        native.rotate(-6f) // Slight dynamic wheelie pose
        renderer.drawMotorcycleBodyAndRider(
            canvas = native,
            ppm = ppm,
            style = spec.style,
            primaryColor = primaryColor,
            accentColor = spec.defaultAccentColor,
            riderLean = -0.18f,
            throttle = 0.6f,
            isCrashed = false,
            wheelBaseM = spec.wheelBaseM,
        )
        native.restore()
    }
}
