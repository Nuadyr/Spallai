package io.github.nuadyr.spallai

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val SHIP_NOSE_X = 13f
private const val SHIP_TAIL_X = -4f
private const val WING_LENGTH = 11f
private const val WING_ANGLE = 2.3f
const val FLAME = 3f
const val FLAME_ROOT = -6f
private const val FLAME_BASE = -15f
private const val FLICKER = 4f
private const val FLICKER_RATE = 40f

private val WING_X = WING_LENGTH * cos(WING_ANGLE)
private val WING_Y = WING_LENGTH * sin(WING_ANGLE)
val HULL = Poly(floatArrayOf(SHIP_NOSE_X, 0f, WING_X, WING_Y, SHIP_TAIL_X, 0f, WING_X, -WING_Y))

fun flameTip(t: Float) = FLAME_BASE - FLICKER * abs(sin(t * FLICKER_RATE))

fun flameShape(t: Float): Poly {
    val tip = flameTip(t)
    val half = FLAME / 2
    return Poly(floatArrayOf(FLAME_ROOT, -half, FLAME_ROOT, half, tip, half, tip, -half), 0f)
}
