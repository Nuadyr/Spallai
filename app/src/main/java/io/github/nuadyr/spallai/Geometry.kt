package io.github.nuadyr.spallai

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val TAU = (2 * PI).toFloat()
const val FULL_TURN_DEG = 360f
const val LINE = 1.8f

/** Half the stroke, so hits match the visible edge of an outline. */
const val EDGE = LINE / 2

/** Numbers per point in an outline: x then y. */
const val XY = 2
private const val STEPS = 16
private const val PER_CURVE = 6

/** Closed outline as x,y pairs. Drawing and collision share these points. */
class Poly(
    val pts: FloatArray,
    val pad: Float = EDGE,
) {
    val size get() = pts.size / XY
    val extent by lazy { (0 until size).maxOfOrNull { hypot(xAt(it), yAt(it)) } ?: 0f }

    fun placeInto(
        out: Poly,
        scale: Float,
        radians: Float,
        dy: Float,
    ) {
        val c = cos(radians) * scale
        val s = sin(radians) * scale
        for (i in 0 until size) {
            val x = xAt(i)
            val y = yAt(i)
            out.pts[i * XY] = x * c - y * s
            out.pts[i * XY + 1] = x * s + y * c + dy
        }
    }

    fun xAt(i: Int) = pts[i * XY]

    fun yAt(i: Int) = pts[i * XY + 1]

    /** Calls [action] with the two ends of every edge, closing the outline. */
    inline fun forEachEdge(action: (from: Int, to: Int) -> Unit) {
        for (to in 0 until size) {
            action((to + size - 1) % size, to)
        }
    }

    fun contains(
        x: Float,
        y: Float,
    ): Boolean {
        var inside = false
        forEachEdge { j, i ->
            val ax = xAt(i)
            val ay = yAt(i)
            if ((ay > y) != (yAt(j) > y) && x < (xAt(j) - ax) * (y - ay) / (yAt(j) - ay) + ax) {
                inside = !inside
            }
        }
        return inside
    }

    /** True if a circle of [radius] swept from a to b touches this shape. */
    fun sweptBy(
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
        radius: Float,
    ): Boolean {
        if (contains(bx, by)) {
            return true
        }
        forEachEdge { j, i ->
            if (segments(ax, ay, bx, by, xAt(j), yAt(j), xAt(i), yAt(i)) <= radius * radius) {
                return true
            }
        }
        return false
    }

    /** True if [other], offset by ox,oy from this shape, comes within [gap]. */
    fun overlaps(
        other: Poly,
        ox: Float,
        oy: Float,
        gap: Float,
    ): Boolean {
        if (size == 0 || other.size == 0) {
            return false
        }
        if (contains(other.xAt(0) + ox, other.yAt(0) + oy) || other.contains(xAt(0) - ox, yAt(0) - oy)) {
            return true
        }
        other.forEachEdge { j, i ->
            if (sweptBy(other.xAt(j) + ox, other.yAt(j) + oy, other.xAt(i) + ox, other.yAt(i) + oy, gap)) {
                return true
            }
        }
        return false
    }
}

/** Squared distance from a point to a segment. */
fun pointSegment(
    px: Float,
    py: Float,
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float,
): Float {
    val dx = bx - ax
    val dy = by - ay
    val len = dx * dx + dy * dy
    val t = if (len == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / len).coerceIn(0f, 1f)
    val ex = px - ax - t * dx
    val ey = py - ay - t * dy
    return ex * ex + ey * ey
}

private fun side(
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float,
    px: Float,
    py: Float,
) = (bx - ax) * (py - ay) - (by - ay) * (px - ax)

/** Squared distance between segments ab and cd; zero if they cross. */
private fun segments(
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float,
    cx: Float,
    cy: Float,
    dx: Float,
    dy: Float,
): Float {
    if (side(cx, cy, dx, dy, ax, ay) * side(cx, cy, dx, dy, bx, by) < 0f &&
        side(ax, ay, bx, by, cx, cy) * side(ax, ay, bx, by, dx, dy) < 0f
    ) {
        return 0f
    }
    return minOf(
        pointSegment(ax, ay, cx, cy, dx, dy),
        pointSegment(bx, by, cx, cy, dx, dy),
        pointSegment(cx, cy, ax, ay, bx, by),
        pointSegment(dx, dy, ax, ay, bx, by),
    )
}

/** Flattens cubic curves: a start point, then control, control, end for each curve. */
fun curves(vararg p: Float): Poly {
    val count = (p.size - 2) / PER_CURVE
    val out = FloatArray(count * STEPS * XY)
    var x = p[0]
    var y = p[1]
    var n = 0
    for (s in 0 until count) {
        val i = 2 + s * PER_CURVE
        for (k in 1..STEPS) {
            val t = k.toFloat() / STEPS
            val u = 1 - t
            val a = u * u * u
            val b = 3 * u * u * t
            val c = 3 * u * t * t
            val d = t * t * t
            out[n++] = a * x + b * p[i] + c * p[i + 2] + d * p[i + 4]
            out[n++] = a * y + b * p[i + 1] + c * p[i + 3] + d * p[i + 5]
        }
        x = p[i + 4]
        y = p[i + 5]
    }
    return Poly(out)
}

val NONE = Poly(FloatArray(0))

/** A shape at the start and end of a tick, placed around its own centre. */
class Part(
    val was: Poly,
    val now: Poly,
)

/**
 * True if b touched a at any moment of a tick: a corner of one must cross or near an edge of the other.
 * x,y is b's centre minus a's at the end, dx,dy how much that changed, turn how far a rotated.
 */
fun meets(
    a: Part,
    b: Part,
    x: Float,
    y: Float,
    dx: Float,
    dy: Float,
    turn: Float,
): Boolean {
    val gap = a.now.pad + b.now.pad
    if (a.now.overlaps(b.now, x, y, gap)) {
        return true
    }
    val c = cos(turn)
    val s = sin(turn)
    for (i in 0 until b.now.size) {
        val px = b.was.xAt(i) + x - dx
        val py = b.was.yAt(i) + y - dy
        if (a.now.sweptBy(
                px * c - py * s,
                px * s + py * c,
                b.now.xAt(i) + x,
                b.now.yAt(i) + y,
                gap,
            )
        ) {
            return true
        }
    }
    for (i in 0 until a.now.size) {
        if (b.now.sweptBy(
                a.was.xAt(i) - x + dx,
                a.was.yAt(i) - y + dy,
                a.now.xAt(i) - x,
                a.now.yAt(i) - y,
                gap,
            )
        ) {
            return true
        }
    }
    return false
}

fun twinPart(p: Poly) = Part(Poly(p.pts.copyOf(), p.pad), Poly(p.pts.copyOf(), p.pad))

/** Keeps the old placement to sweep from, then turns and scales [shape] into place. */
fun Part.moveTo(
    shape: Poly,
    scale: Float,
    radians: Float,
) {
    now.pts.copyInto(was.pts)
    shape.placeInto(now, scale, radians, 0f)
}
