package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private const val TURN = 4.8f
private const val THRUST = 420f
private const val DRAG = 1.2f
private const val MAX_SPEED = 280f

/** Screen angles grow clockwise, so a quarter turn back points up. */
private val CENTRE = Vec(0.5f, 0.5f)
private const val QUARTERS = 4
val NOSE_UP = -TAU / QUARTERS

class ShipMovement {
    var heading = NOSE_UP
        private set
    private var jumpQueued = false

    fun queueJump() {
        jumpQueued = true
    }

    fun steer(
        shipBody: Body,
        pad: Input,
        arena: Arena,
        dt: Float,
    ) {
        if (pad.left) {
            heading -= TURN * dt
        }
        if (pad.right) {
            heading += TURN * dt
        }
        if (pad.thrust) {
            shipBody.vx += cos(heading) * THRUST * dt
            shipBody.vy += sin(heading) * THRUST * dt
        }
        val speed = sqrt(shipBody.vx * shipBody.vx + shipBody.vy * shipBody.vy)
        val keep = exp(-DRAG * dt) * if (speed > MAX_SPEED) MAX_SPEED / speed else 1f
        shipBody.vx *= keep
        shipBody.vy *= keep
        arena.move(shipBody, dt)
    }

    /** Makes a queued hyperspace jump. True if it went fatally wrong. */
    fun jump(
        shipBody: Body,
        bags: Bags,
        arena: Arena,
    ): Boolean {
        if (!jumpQueued) {
            return false
        }
        jumpQueued = false
        place(shipBody, bags.jumpCell.draw(), arena)
        return bags.jumpFatal.draw()
    }

    /** Moves the ship to the spot furthest from every hazard. */
    fun respawn(
        shipBody: Body,
        hazards: List<Body>,
        arena: Arena,
    ) {
        val spot =
            (listOf(CENTRE) + matrix(LANES, ROWS, ::Vec)).maxBy { p ->
                hazards.minOfOrNull {
                    hypot(
                        it.x - p.across * arena.w,
                        it.y - p.down * arena.h,
                    ) - it.reach
                } ?: Float.MAX_VALUE
            }
        place(shipBody, spot, arena)
        shipBody.mx = 0f
        shipBody.my = 0f
    }

    private fun place(
        shipBody: Body,
        cell: Vec,
        arena: Arena,
    ) {
        shipBody.x = cell.across * arena.w
        shipBody.y = cell.down * arena.h
        shipBody.vx = 0f
        shipBody.vy = 0f
    }
}
