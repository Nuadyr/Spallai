package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val ROCK_BIG = 36f
const val ROCK_MID = ROCK_BIG / SHRINK
const val ROCK_SMALL = ROCK_MID / SHRINK
private const val WAVE_BREAK = 1.5f
private const val WAVE_BASE = 4
private const val WAVE_GROWTH = 2
private const val WAVE_CAP = 11

/** Rocks in play are topped up to this while the wave still has reserves. */
private const val MIN_ACTIVE_ROCKS = WAVE_BASE
private const val MAX_BACKFILL_PER_TICK = 2

/** Finite, so a wave can still be cleared and the next one can start. */
private const val BACKFILL_PER_WAVE = 4

class RockSpawn {
    private var wave = 0
    private var breakLeft = 0f
    private var reserve = 0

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
                backfill(rocks, bags, arena)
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
            spawnAtEdge(rocks, bags, arena)
        }
        reserve = BACKFILL_PER_WAVE
        wave++
    }

    private fun backfill(
        rocks: MutableList<Rock>,
        bags: Bags,
        arena: Arena,
    ) {
        val needed = minOf(MIN_ACTIVE_ROCKS - rocks.size, MAX_BACKFILL_PER_TICK, reserve)
        repeat(needed.coerceAtLeast(0)) {
            spawnAtEdge(rocks, bags, arena)
            reserve--
        }
    }

    private fun spawnAtEdge(
        rocks: MutableList<Rock>,
        bags: Bags,
        arena: Arena,
    ) {
        val (side, at) = bags.rockEdge.draw()
        val rock = newRock(0f, 0f, bags.rockVelocity.draw(), bags.rockSize.draw(), bags)
        val body = rock.rockBody
        // Just off screen by the rock's own reach; any further and wrap() would pop it into view.
        body.x =
            when (side) {
                Side.LEFT -> -body.reach
                Side.RIGHT -> arena.w + body.reach
                else -> at * arena.w
            }
        body.y =
            when (side) {
                Side.TOP -> -body.reach
                Side.BOTTOM -> arena.h + body.reach
                else -> at * arena.h
            }
        rocks += rock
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
