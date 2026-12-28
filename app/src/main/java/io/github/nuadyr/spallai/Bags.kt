package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.sin

const val ROCK_CORNERS = 10
private const val JAG_MIN = 0.7f
private const val JAG_RANGE = 0.35f
private const val HEADINGS = 8
private const val BIG_WEIGHT = 5
private const val MID_WEIGHT = 3
private const val SMALL_WEIGHT = 2
private const val JUMP_SAFE = 14
private const val JUMP_FATAL = 2
val LANES = listOf(0.125f, 0.375f, 0.625f, 0.875f)
val ROWS = listOf(0.1f, 0.26f, 0.42f, 0.58f, 0.74f, 0.9f)
private val ROCK_SPEEDS = listOf(30f, 45f, 60f)
private val PIECE_SPEEDS = listOf(60f, 80f, 100f)
private val DRIFTS = listOf(-30f, 0f, 30f)
private val AIM_ERRORS = listOf(-0.15f, -0.075f, 0f, 0.075f, 0.15f)
private val ANGLES = List(HEADINGS) { (it + 0.5f) * TAU / HEADINGS }

private fun velocities(speeds: List<Float>) = matrix(ANGLES, speeds) { a, v -> Vec(cos(a) * v, sin(a) * v) }

/** One bag per random layer, so draws in one never disturb the balance of another. */
class Bags {
    val rockSize =
        Bag(List(BIG_WEIGHT) { ROCK_BIG } + List(MID_WEIGHT) { ROCK_MID } + List(SMALL_WEIGHT) { ROCK_SMALL })
    val rockEdge = Bag(matrix(Side.entries, LANES, ::Edge))
    val rockVelocity = Bag(velocities(ROCK_SPEEDS))
    val pieceVelocity = Bag(velocities(PIECE_SPEEDS))
    val jag = Bag(List(ROCK_CORNERS) { JAG_MIN + it * JAG_RANGE / (ROCK_CORNERS - 1) })
    val saucerSize = Bag(listOf(SAUCER_SMALL, SAUCER_BIG, SAUCER_BIG, SAUCER_BIG))
    val saucerEntry =
        Bag(
            matrix(matrix(listOf(1f, -1f), LANES, ::Pair), DRIFTS) {
                (dir, lane),
                drift,
                ->
                Entry(dir, lane, drift)
            },
        )
    val wildShot = Bag(ANGLES)
    val aimError = Bag(AIM_ERRORS)
    val jumpCell = Bag(matrix(LANES, ROWS, ::Vec))
    val jumpFatal = Bag(List(JUMP_SAFE) { false } + List(JUMP_FATAL) { true })
}
