package io.github.nuadyr.spallai

import kotlin.math.hypot

/**
 * Unit direction from [b] to [a] where they meet: the line between the closest points of the two outlines.
 * Measured at the start of the tick, before either outline could sink into the other.
 */
fun contactNormal(
    a: Body,
    b: Body,
): Vec {
    val x = (a.x - a.mx) - (b.x - b.mx)
    val y = (a.cy - a.my) - (b.cy - b.my)
    // Outlines that already overlap have no gap to measure, so use the line between centres.
    if (a.shape.overlaps(b.shape, -x, -y, 0f)) {
        return unit(x, y)
    }
    val offB = nearest(a.shape, b.shape, x, y)
    val offA = nearest(b.shape, a.shape, -x, -y)
    return if (square(offB) <= square(offA)) unit(offB.across, offB.down) else unit(-offA.across, -offA.down)
}

private fun square(v: Vec) = v.across * v.across + v.down * v.down

private fun unit(
    x: Float,
    y: Float,
): Vec {
    val length = hypot(x, y)
    return if (length > 0f) Vec(x / length, y / length) else Vec(1f, 0f)
}

/** Shortest step from the [faces] outline to a corner of [corners], whose centre sits at ox,oy. */
private fun nearest(
    corners: Poly,
    faces: Poly,
    ox: Float,
    oy: Float,
): Vec {
    var best = Vec(Float.MAX_VALUE, 0f)
    for (i in 0 until corners.size) {
        val px = corners.xAt(i) + ox
        val py = corners.yAt(i) + oy
        faces.forEachEdge { j, k ->
            val step = fromSegment(px, py, faces.xAt(j), faces.yAt(j), faces.xAt(k), faces.yAt(k))
            if (square(step) < square(best)) {
                best = step
            }
        }
    }
    return best
}

/** The step to point p from the closest place on segment ab. */
private fun fromSegment(
    px: Float,
    py: Float,
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float,
): Vec {
    val dx = bx - ax
    val dy = by - ay
    val length = dx * dx + dy * dy
    val t = if (length == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / length).coerceIn(0f, 1f)
    return Vec(px - ax - t * dx, py - ay - t * dy)
}
