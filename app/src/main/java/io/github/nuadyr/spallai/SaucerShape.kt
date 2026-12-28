package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.sin

const val BOB_RATE = 4f
private const val BOB = 0.08f
private const val TILT = 0.3f
private const val GLOW_POINTS = 24
private const val GLOW_Y = 0.41f
private const val GLOW_RX = 0.45f
private const val GLOW_RY = 0.15f

fun ufoBob(
    t: Float,
    r: Float,
) = sin(t * BOB_RATE) * r * BOB

/** Degrees. */
fun ufoTilt(vy: Float) = vy * TILT

val DISC = curves(-1.3f, 0.02f, -0.8f, -0.45f, 0.8f, -0.45f, 1.3f, 0.02f, 0.8f, 0.52f, -0.8f, 0.52f, -1.3f, 0.02f)
val DOME =
    curves(
        -0.55f,
        -0.24f,
        -0.5f,
        -0.95f,
        0.5f,
        -0.95f,
        0.55f,
        -0.24f,
        0.3f,
        -0.12f,
        -0.3f,
        -0.12f,
        -0.55f,
        -0.24f,
    )
val GLOW =
    Poly(
        FloatArray(GLOW_POINTS * XY) {
            val a = (it / XY) * TAU / GLOW_POINTS
            if (it % XY == 0) GLOW_RX * cos(a) else GLOW_Y + GLOW_RY * sin(a)
        },
        0f,
    )
