package io.github.nuadyr.spallai

import kotlin.math.hypot

private const val ARENA_W = 400f
private const val ARENA_START_H = 600f
private const val SHIP_REACH = 20f

/** Position and velocity: the part every entity shares. */
class Body(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val r: Float,
    val shape: Poly = NONE,
    val reach: Float = reachOf(r, shape),
) {
    /** Movement during the last tick, for swept tests. */
    var mx = 0f
    var my = 0f

    /** Vertical bob, so collision sits where the body is drawn. */
    var lift = 0f
    val cy get() = y + lift

    /** Could these two have touched during this tick, given their radii? */
    fun near(
        other: Body,
        ownRadius: Float,
        otherRadius: Float,
    ): Boolean {
        val d = ownRadius + otherRadius + hypot(mx - other.mx, my - other.my)
        val dx = x - other.x
        val dy = cy - other.cy
        return dx * dx + dy * dy <= d * d
    }
}

private fun reachOf(
    r: Float,
    shape: Poly,
) = when {
    shape === HULL -> SHIP_REACH
    shape.size == 0 -> r
    else -> shape.extent + shape.pad
}

class Arena {
    val w = ARENA_W
    var h = ARENA_START_H

    /** Wraps only once fully off screen, so nothing pops at an edge. */
    fun wrap(
        v: Float,
        span: Float,
        margin: Float,
    ) = (v + margin).mod(span + margin * 2) - margin

    fun move(
        b: Body,
        dt: Float,
    ) {
        b.mx = b.vx * dt
        b.my = b.vy * dt
        b.x = wrap(b.x + b.mx, w, b.reach)
        b.y = wrap(b.y + b.my, h, b.reach)
    }
}
