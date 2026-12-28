package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val ROCK_BIG = 36f
private const val WAVE_BREAK = 1.5f
private const val WAVE_BASE = 4
private const val WAVE_GROWTH = 2
private const val WAVE_CAP = 11

class RockSpawn {
    private var wave = 0
    private var breakLeft = 0f

    /** Runs the wave clock. Returns the phase to enter, or null to stay. */
    fun step(
        dt: Float,
        current: Phase,
        rocks: MutableList<Rock>,
        bags: Bags,
        arena: Arena,
    ): Phase? {
        when (current) {
            Phase.BREAK -> {
                breakLeft -= dt
                if (breakLeft <= 0f) {
                    spawnWave(rocks, bags, arena)
                    return Phase.PLAY
                }
            }

            Phase.PLAY -> {
                if (rocks.isEmpty()) {
                    breakLeft = WAVE_BREAK
                    return Phase.BREAK
                }
            }

            Phase.OVER -> {}
        }
        return null
    }

    private fun spawnWave(
        rocks: MutableList<Rock>,
        bags: Bags,
        arena: Arena,
    ) {
        repeat(min(WAVE_BASE + wave * WAVE_GROWTH, WAVE_CAP)) {
            val (side, at) = bags.rockEdge.draw()
            val x =
                when (side) {
                    Side.LEFT -> -ROCK_BIG;
                    Side.RIGHT -> arena.w + ROCK_BIG;
                    else -> at * arena.w
                }
            val y =
                when (side) {
                    Side.TOP -> -ROCK_BIG;
                    Side.BOTTOM -> arena.h + ROCK_BIG;
                    else -> at * arena.h
                }
            rocks += newRock(x, y, bags.rockVelocity.draw(), ROCK_BIG, bags)
        }
        wave++
    }

    fun newRock(
        x: Float,
        y: Float,
        v: Vec,
        r: Float,
        bags: Bags,
    ): Rock {
        val pts = FloatArray(ROCK_CORNERS * XY)
        for (i in 0 until ROCK_CORNERS) {
            val a = i * TAU / ROCK_CORNERS
            val d = r * bags.jag.draw()
            pts[i * XY] = cos(a) * d
            pts[i * XY + 1] = sin(a) * d
        }
        return Rock(Body(x, y, v.across, v.down, r, Poly(pts)))
    }
}
