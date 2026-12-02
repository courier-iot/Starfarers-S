package com.courieriot.starfarers.ui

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val drift: Int, val blinks: Int, val tint: Color)

/** Slowly drifting, twinkling stars with two soft nebula glows. */
@Composable
fun Starfield(modifier: Modifier = Modifier) {
    val stars = remember {
        val rnd = Random(42)
        val tints = listOf(Color.White, Color(0xFFBFD9FF), Color(0xFFFFE3B0), Color(0xFFD9C2FF))
        List(140) {
            Star(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                r = 0.6f + rnd.nextFloat() * 1.8f,
                phase = rnd.nextFloat() * 2f * PI.toFloat(),
                drift = 1 + rnd.nextInt(2),
                blinks = 10 + rnd.nextInt(30),
                tint = tints[rnd.nextInt(tints.size)],
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "stars")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(90_000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x335B2A99), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.2f),
                radius = w * 0.7f,
            ),
            radius = w * 0.7f,
            center = Offset(w * 0.85f, h * 0.2f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x2A0E6B8C), Color.Transparent),
                center = Offset(w * 0.1f, h * 0.8f),
                radius = w * 0.8f,
            ),
            radius = w * 0.8f,
            center = Offset(w * 0.1f, h * 0.8f),
        )
        val twoPi = 2f * PI.toFloat()
        for (s in stars) {
            // Drift downward a whole number of screens per loop so the wrap is seamless.
            val y = ((s.y + t * s.drift) % 1f) * h
            val twinkle = 0.45f + 0.55f * ((sin(t * twoPi * s.blinks + s.phase) + 1f) / 2f)
            drawCircle(color = s.tint.copy(alpha = twinkle), radius = s.r, center = Offset(s.x * w, y))
        }
    }
}
