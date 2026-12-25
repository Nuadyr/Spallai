package io.github.nuadyr.spallai
import kotlin.math.*

const val LINE = 1.8f
/** Half the stroke, so hits match the visible edge of an outline. */
const val EDGE = LINE / 2
const val BOB_RATE = 4f
private const val BOB = 0.08f
private const val TILT = 0.3f
private const val STEPS = 16
private const val PER_CURVE = 6
const val FULL_TURN_DEG = 360f
private const val SHIP_NOSE_X = 13f
private const val SHIP_TAIL_X = -4f
private const val WING_LENGTH = 11f
private const val WING_ANGLE = 2.3f

fun ufoBob(t: Float, r: Float) = sin(t * BOB_RATE) * r * BOB
/** Degrees. */
fun ufoTilt(vy: Float) = vy * TILT

/** Closed outline as x,y pairs. Drawing and collision share these points. */
class Poly(val pts: FloatArray, val pad: Float = EDGE) {
    val size get() = pts.size / 2
    val extent by lazy { (0 until size).maxOfOrNull { hypot(pts[it * 2], pts[it * 2 + 1]) } ?: 0f }

    fun placeInto(out: Poly, scale: Float, radians: Float, dy: Float) {
        val c = cos(radians) * scale; val s = sin(radians) * scale
        for (i in 0 until size) {
            val x = pts[i * 2]; val y = pts[i * 2 + 1]
            out.pts[i * 2] = x * c - y * s
            out.pts[i * 2 + 1] = x * s + y * c + dy
        }
    }

    fun contains(x: Float, y: Float): Boolean {
        var inside = false
        var j = size - 1
        for (i in 0 until size) {
            val ax = pts[i * 2]; val ay = pts[i * 2 + 1]; val bx = pts[j * 2]; val by = pts[j * 2 + 1]
            if ((ay > y) != (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax) inside = !inside
            j = i
        }
        return inside
    }

    /** True if a circle of [radius] swept from a to b touches this shape. */
    fun sweptBy(ax: Float, ay: Float, bx: Float, by: Float, radius: Float): Boolean {
        if (contains(bx, by)) return true
        var j = size - 1
        for (i in 0 until size) {
            if (segments(ax, ay, bx, by, pts[j * 2], pts[j * 2 + 1], pts[i * 2], pts[i * 2 + 1]) <= radius * radius) return true
            j = i
        }
        return false
    }

    /** True if [other], offset by ox,oy from this shape, comes within [gap]. */
    fun overlaps(other: Poly, ox: Float, oy: Float, gap: Float): Boolean {
        if (size == 0 || other.size == 0) return false
        if (contains(other.pts[0] + ox, other.pts[1] + oy) || other.contains(pts[0] - ox, pts[1] - oy)) return true
        var j = other.size - 1
        for (i in 0 until other.size) {
            if (sweptBy(other.pts[j * 2] + ox, other.pts[j * 2 + 1] + oy, other.pts[i * 2] + ox, other.pts[i * 2 + 1] + oy, gap)) return true
            j = i
        }
        return false
    }
}

/** Squared distance from a point to a segment. */
fun pointSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax; val dy = by - ay; val len = dx * dx + dy * dy
    val t = if (len == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / len).coerceIn(0f, 1f)
    val ex = px - ax - t * dx; val ey = py - ay - t * dy
    return ex * ex + ey * ey
}

private fun side(ax: Float, ay: Float, bx: Float, by: Float, px: Float, py: Float) = (bx - ax) * (py - ay) - (by - ay) * (px - ax)

/** Squared distance between segments ab and cd; zero if they cross. */
private fun segments(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, dx: Float, dy: Float): Float {
    if (side(cx, cy, dx, dy, ax, ay) * side(cx, cy, dx, dy, bx, by) < 0f &&
        side(ax, ay, bx, by, cx, cy) * side(ax, ay, bx, by, dx, dy) < 0f) return 0f
    return minOf(
        pointSegment(ax, ay, cx, cy, dx, dy), pointSegment(bx, by, cx, cy, dx, dy),
        pointSegment(cx, cy, ax, ay, bx, by), pointSegment(dx, dy, ax, ay, bx, by),
    )
}

/** Flattens cubic curves: a start point, then control, control, end for each curve. */
private fun curves(vararg p: Float): Poly {
    val count = (p.size - 2) / PER_CURVE
    val out = FloatArray(count * STEPS * 2)
    var x = p[0]; var y = p[1]; var n = 0
    for (s in 0 until count) {
        val i = 2 + s * PER_CURVE
        for (k in 1..STEPS) {
            val t = k.toFloat() / STEPS; val u = 1 - t
            val a = u * u * u; val b = 3 * u * u * t; val c = 3 * u * t * t; val d = t * t * t
            out[n++] = a * x + b * p[i] + c * p[i + 2] + d * p[i + 4]
            out[n++] = a * y + b * p[i + 1] + c * p[i + 3] + d * p[i + 5]
        }
        x = p[i + 4]; y = p[i + 5]
    }
    return Poly(out)
}

val NONE = Poly(FloatArray(0))
private val WING_X = WING_LENGTH * cos(WING_ANGLE)
private val WING_Y = WING_LENGTH * sin(WING_ANGLE)
val HULL = Poly(floatArrayOf(SHIP_NOSE_X, 0f, WING_X, WING_Y, SHIP_TAIL_X, 0f, WING_X, -WING_Y))
val DISC = curves(-1.3f, 0.02f, -0.8f, -0.45f, 0.8f, -0.45f, 1.3f, 0.02f, 0.8f, 0.52f, -0.8f, 0.52f, -1.3f, 0.02f)
val DOME = curves(-0.55f, -0.24f, -0.5f, -0.95f, 0.5f, -0.95f, 0.55f, -0.24f, 0.3f, -0.12f, -0.3f, -0.12f, -0.55f, -0.24f)

const val FLAME = 3f
const val FLAME_ROOT = -6f
private const val FLAME_BASE = -15f
private const val FLICKER = 4f
private const val FLICKER_RATE = 40f
private const val GLOW_POINTS = 24
private const val GLOW_Y = 0.41f
private const val GLOW_RX = 0.45f
private const val GLOW_RY = 0.15f

fun flameTip(t: Float) = FLAME_BASE - FLICKER * abs(sin(t * FLICKER_RATE))
fun flameShape(t: Float): Poly {
    val tip = flameTip(t); val half = FLAME / 2
    return Poly(floatArrayOf(FLAME_ROOT, -half, FLAME_ROOT, half, tip, half, tip, -half), 0f)
}
val GLOW = Poly(FloatArray(GLOW_POINTS * 2) {
    val a = (it / 2) * (2 * PI).toFloat() / GLOW_POINTS
    if (it % 2 == 0) GLOW_RX * cos(a) else GLOW_Y + GLOW_RY * sin(a)
}, 0f)

/** A shape at the start and end of a tick, placed around its own centre. */
class Part(val was: Poly, val now: Poly)

/**
 * True if b touched a at any moment of a tick: a corner of one must cross or near an edge of the other.
 * x,y is b's centre minus a's at the end, dx,dy how much that changed, turn how far a rotated.
 */
fun meets(a: Part, b: Part, x: Float, y: Float, dx: Float, dy: Float, turn: Float): Boolean {
    val gap = a.now.pad + b.now.pad
    if (a.now.overlaps(b.now, x, y, gap)) return true
    val c = cos(turn); val s = sin(turn)
    for (i in 0 until b.now.size) {
        val px = b.was.pts[i * 2] + x - dx; val py = b.was.pts[i * 2 + 1] + y - dy
        if (a.now.sweptBy(px * c - py * s, px * s + py * c, b.now.pts[i * 2] + x, b.now.pts[i * 2 + 1] + y, gap)) return true
    }
    for (i in 0 until a.now.size) {
        if (b.now.sweptBy(a.was.pts[i * 2] - x + dx, a.was.pts[i * 2 + 1] - y + dy, a.now.pts[i * 2] - x, a.now.pts[i * 2 + 1] - y, gap)) return true
    }
    return false
}
