package com.example.ui.components

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import com.example.entities.BikeCustomization
import com.example.entities.CustomizationCatalog
import com.example.entities.MotorcycleSpec
import com.example.game.GameRenderer
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BikePreviewCanvas(
    spec: MotorcycleSpec,
    customization: BikeCustomization,
    modifier: Modifier = Modifier,
    inspectYawDeg: Float = 0f,
    pitchDeg: Float = -5f,
    animateIdle: Boolean = true,
    showRider: Boolean = true,
) {
    val renderer = remember { GameRenderer() }
    val shadowPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }

    val transition = rememberInfiniteTransition(label = "bikeIdle")
    val bobPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "bob",
    )
    val wheelSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "glow",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val ppm = minOf(w / 2.78f, h / (if (pitchDeg < -10f) 2.16f else if (showRider) 1.98f else 1.76f))
        val idleBobPx = if (animateIdle) sin(bobPhase) * 4.5f else 0f
        val suspBob = if (animateIdle) (0.025f + sin(bobPhase) * 0.02f) else 0f

        val cx = w * 0.50f
        val cy = h * (if (pitchDeg < -10f) 0.64f else if (showRider) 0.71f else 0.68f) + idleBobPx
        val native: AndroidCanvas = drawContext.canvas.nativeCanvas

        // Perspective foreshortening from inspectYawDeg (-35..+35 deg)
        val yawRad = Math.toRadians(inspectYawDeg.toDouble()).toFloat()
        val horizScale = cos(yawRad).coerceIn(0.65f, 1.0f)
        val bodyColor = customization.bodyColor ?: spec.defaultPrimaryColor
        val rimColor = CustomizationCatalog.rimById(customization.rimColorId).colorInt
        val trail = CustomizationCatalog.trailById(customization.tireTrailId)

        // Turntable ground shadow & trail aura
        shadowPaint.color = AndroidColor.argb(
            (75 * glowPulse).toInt(),
            AndroidColor.red(bodyColor),
            AndroidColor.green(bodyColor),
            AndroidColor.blue(bodyColor),
        )
        native.drawOval(
            cx - spec.wheelBaseM * 0.68f * ppm * horizScale,
            cy + ppm * 0.33f,
            cx + spec.wheelBaseM * 0.68f * ppm * horizScale,
            cy + ppm * 0.43f,
            shadowPaint,
        )

        // Subtle tire trail shimmer behind rear wheel
        if (animateIdle) {
            shadowPaint.color = AndroidColor.argb(
                (100 * glowPulse).toInt(),
                AndroidColor.red(trail.colorHex),
                AndroidColor.green(trail.colorHex),
                AndroidColor.blue(trail.colorHex),
            )
            native.drawOval(
                cx - spec.wheelBaseM * 0.95f * ppm * horizScale,
                cy + spec.wheelRadiusM * ppm * 0.45f,
                cx - spec.wheelBaseM * 0.42f * ppm * horizScale,
                cy + spec.wheelRadiusM * ppm * 0.90f,
                shadowPaint,
            )
        }

        val halfBase = spec.wheelBaseM * 0.5f * ppm
        val wheelR = spec.wheelRadiusM * ppm
        val spin = if (animateIdle) -wheelSpin else 0f

        native.save()
        native.translate(cx, cy)
        native.scale(horizScale, 1f)
        native.rotate(pitchDeg + if (animateIdle) sin(bobPhase) * 1.4f else 0f)

        renderer.drawStyledWheel(
            canvas = native,
            cx = -halfBase,
            cy = 0f,
            radiusPx = wheelR,
            spinRad = spin,
            rimColor = rimColor,
            accentColor = spec.defaultAccentColor,
            spokeStyle = spec.spokeStyle,
        )
        renderer.drawStyledWheel(
            canvas = native,
            cx = halfBase,
            cy = 0f,
            radiusPx = wheelR,
            spinRad = spin,
            rimColor = rimColor,
            accentColor = spec.defaultAccentColor,
            spokeStyle = spec.spokeStyle,
        )
        renderer.drawMotorcycleBodyAndRider(
            canvas = native,
            ppm = ppm,
            spec = spec,
            customization = customization,
            riderLean = if (animateIdle) -0.15f + sin(bobPhase) * 0.04f else -0.15f,
            throttle = 0f,
            isCrashed = false,
            rearSusp = suspBob,
            frontSusp = suspBob,
            showRider = showRider,
        )
        native.restore()
    }
}
