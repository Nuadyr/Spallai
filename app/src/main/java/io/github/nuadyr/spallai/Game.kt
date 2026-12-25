package io.github.nuadyr.spallai
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Path
import kotlin.math.*

val TAU = (2 * PI).toFloat()
/** Screen angles grow clockwise, so a quarter turn back points up. */
private val NOSE_UP = -TAU / 4
const val SAUCER_BIG = 18f
const val SAUCER_SMALL = 11f
private const val SHIP_R = 9f
private const val SUB_STEP = 1f / 240
private const val UFO_EXTENT = 1.4f
private const val SHIP_REACH = 20f
private const val TURN = 4.8f
private const val THRUST = 420f
private const val DRAG = 1.2f
private const val MAX_SPEED = 280f
private const val SHOT_SPEED = 400f
private const val SHOT_LIFE = 0.85f
private const val SHOT_R = 2.5f
private const val NOSE = 12f
private const val MAX_SHOTS = 6
private const val FIRE_GAP = 0.17f
private const val FIRE_BUFFER = 0.15f
private const val SAFE_TIME = 2f
private const val ROCK_BIG = 36f
private const val ROCK_TINY = 10f
private const val POINTS = 10
private const val JAG_MIN = 0.7f
private const val JAG_RANGE = 0.35f
private const val SAUCER_WAIT = 15f
private const val SAUCER_GAP = 1.2f
private const val EXTRA_SHIP = 10_000
private const val START_LIVES = 3
private const val WAVE_BREAK = 1.5f
private const val WAVE_BASE = 4
private const val WAVE_GROWTH = 2
private const val WAVE_CAP = 11
private const val FIRST_SHOT = 1f
private const val SAUCER_SPEED = 70f
private const val SAUCER_SHOT_SPEED = 220f
private const val SAUCER_SHOT_LIFE = 1.4f
private const val HEADINGS = 8
private const val PIECES = 2
private const val SCORE_ROCK_BIG = 20
private const val SCORE_ROCK_MID = 50
private const val SCORE_ROCK_SMALL = 100
private const val SCORE_SAUCER_BIG = 200
private const val SCORE_SAUCER_SMALL = 1000
private const val JUMP_SAFE = 14
private const val JUMP_FATAL = 2
private const val ARENA_W = 400f
private const val ARENA_START_H = 600f
/** Rocks above these radii score as big or mid; anything smaller is a small one. */
private const val BIG_OVER = 30f
private const val MID_OVER = 15f
private const val SHRINK = 2f
private const val SMALL_SAUCER_SCORE = 10_000
private val LANES = listOf(0.125f, 0.375f, 0.625f, 0.875f)
private val ROWS = listOf(0.1f, 0.26f, 0.42f, 0.58f, 0.74f, 0.9f)
private val ROCK_SPEEDS = listOf(30f, 45f, 60f)
private val PIECE_SPEEDS = listOf(60f, 80f, 100f)
private val DRIFTS = listOf(-30f, 0f, 30f)
private val AIM_ERRORS = listOf(-0.15f, -0.075f, 0f, 0.075f, 0.15f)
private val ANGLES = List(HEADINGS) { (it + 0.5f) * TAU / HEADINGS }

enum class Phase { BREAK, PLAY, OVER }
private enum class Side { LEFT, RIGHT, TOP, BOTTOM }
private sealed interface Blink { data object Down : Blink; class Up(var safeLeft: Float) : Blink }
private sealed interface Gun { data object Ready : Gun; class Cooling(var cooldownLeft: Float) : Gun }
private sealed interface Ufo { class Away(var awayLeft: Float) : Ufo; class Flying(val body: Body, var reload: Float) : Ufo }

private data class Vec(val across: Float, val down: Float)
private data class Edge(val side: Side, val at: Float)
private data class Entry(val dir: Float, val lane: Float, val drift: Float)

private fun velocities(speeds: List<Float>) = matrix(ANGLES, speeds) { a, v -> Vec(cos(a) * v, sin(a) * v) }

/** One bag per random layer, so draws in one never disturb the balance of another. */
private class Bags {
    val rockEdge = Bag(matrix(Side.entries, LANES, ::Edge))
    val rockVelocity = Bag(velocities(ROCK_SPEEDS))
    val pieceVelocity = Bag(velocities(PIECE_SPEEDS))
    val jag = Bag(List(POINTS) { JAG_MIN + it * JAG_RANGE / (POINTS - 1) })
    val saucerSize = Bag(listOf(SAUCER_SMALL, SAUCER_BIG, SAUCER_BIG, SAUCER_BIG))
    val saucerEntry = Bag(matrix(matrix(listOf(1f, -1f), LANES, ::Pair), DRIFTS) { (dir, lane), drift -> Entry(dir, lane, drift) })
    val wildShot = Bag(ANGLES)
    val aimError = Bag(AIM_ERRORS)
    val jumpCell = Bag(matrix(LANES, ROWS, ::Vec))
    val jumpFatal = Bag(List(JUMP_SAFE) { false } + List(JUMP_FATAL) { true })
}


class Body(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, var life: Float = 0f, val mine: Boolean = true, val shape: Poly = NONE) {
    /** Movement during the last tick, for swept tests. */
    var mx = 0f
    var my = 0f
    /** Vertical bob, so collision sits where the body is drawn. */
    var lift = 0f
    val cy get() = y + lift
    var reach = when {
        shape === HULL -> SHIP_REACH
        shape.size == 0 -> r
        else -> shape.extent + shape.pad
    }
    val part by lazy { Part(shape, shape) }
    val outline by lazy {
        Path().apply {
            for (i in 0 until shape.size) {
                if (i == 0) moveTo(shape.pts[0], shape.pts[1]) else lineTo(shape.pts[i * 2], shape.pts[i * 2 + 1])
            }
            close()
        }
    }
}

class Input { var left = false; var right = false; var thrust = false; var fire = false }

class Game {
    val w = ARENA_W
    var h = ARENA_START_H
    val ship = Body(w / 2, h / 2, 0f, 0f, SHIP_R, shape = HULL)
    private fun twinPart(p: Poly) = Part(Poly(p.pts.copyOf(), p.pad), Poly(p.pts.copyOf(), p.pad))
    private val hull = twinPart(HULL)
    private val flame = twinPart(flameShape(0f))
    private val saucerShapes = listOf(DISC, DOME, GLOW)
    private val saucerParts = saucerShapes.map(::twinPart)
    private var placedFor: Body? = null
    private var turned = 0f
    private var lastAngle = NOSE_UP
    var thrusting = false
        private set
    var angle = NOSE_UP
        private set
    val rocks = mutableListOf<Body>()
    val shots = mutableListOf<Body>()
    val input = Input()
    var score by mutableIntStateOf(0)
        private set
    var lives by mutableIntStateOf(START_LIVES)
        private set
    var phase by mutableStateOf(Phase.BREAK)
        private set
    var frame by mutableLongStateOf(0L)
        private set
    var time = 0f
        private set
    private val bags = Bags()
    private var blink: Blink = Blink.Up(SAFE_TIME)
    private var gun: Gun = Gun.Ready
    private var ufo: Ufo = Ufo.Away(SAUCER_WAIT)
    private var wave = 0
    private var breakLeft = 0f
    private var nextShip = EXTRA_SHIP
    private var buffered = 0f
    private var jumpQueued = false

    val over get() = phase == Phase.OVER
    val blinkLeft get() = (blink as? Blink.Up)?.safeLeft ?: 0f
    val saucer get() = (ufo as? Ufo.Flying)?.body
    /** Nothing can hit the ship while it is blinking. */
    private val exposed get() = blink == Blink.Down

    /** The only place the phase changes. OVER is final. */
    private fun enter(next: Phase) { if (phase != Phase.OVER) phase = next }

    /** Remembers a tap so one made during the cooldown is not lost. */
    fun fire() { buffered = FIRE_BUFFER }

    fun jump() { jumpQueued = true }

    private fun stepJump() {
        if (!jumpQueued) return
        jumpQueued = false
        val cell = bags.jumpCell.draw()
        ship.x = cell.across * w; ship.y = cell.down * h; ship.vx = 0f; ship.vy = 0f
        if (bags.jumpFatal.draw()) die()
    }

    private fun stepBlink(dt: Float) {
        val s = blink as? Blink.Up ?: return
        s.safeLeft -= dt
        if (s.safeLeft <= 0f) blink = Blink.Down
    }

    private fun stepGun(dt: Float) {
        when (val g = gun) {
            is Gun.Cooling -> { g.cooldownLeft -= dt; if (g.cooldownLeft <= 0f) gun = Gun.Ready }
            Gun.Ready -> if ((input.fire || buffered > 0f) && shots.count { it.mine } < MAX_SHOTS) {
                val dx = cos(angle); val dy = sin(angle)
                shots += Body(ship.x + dx * NOSE, ship.y + dy * NOSE, dx * SHOT_SPEED, dy * SHOT_SPEED, SHOT_R, SHOT_LIFE)
                buffered = 0f
                gun = Gun.Cooling(FIRE_GAP)
            }
        }
        buffered -= dt
    }

    private fun newRock(x: Float, y: Float, v: Vec, r: Float): Body {
        val pts = FloatArray(POINTS * 2)
        for (i in 0 until POINTS) {
            val a = i * TAU / POINTS; val d = r * bags.jag.draw()
            pts[i * 2] = cos(a) * d; pts[i * 2 + 1] = sin(a) * d
        }
        return Body(x, y, v.across, v.down, r, shape = Poly(pts))
    }

    private fun spawnWave() {
        repeat(min(WAVE_BASE + wave * WAVE_GROWTH, WAVE_CAP)) {
            val (side, at) = bags.rockEdge.draw()
            val x = when (side) { Side.LEFT -> -ROCK_BIG; Side.RIGHT -> w + ROCK_BIG; else -> at * w }
            val y = when (side) { Side.TOP -> -ROCK_BIG; Side.BOTTOM -> h + ROCK_BIG; else -> at * h }
            rocks += newRock(x, y, bags.rockVelocity.draw(), ROCK_BIG)
        }
        wave++
    }

    private fun stepWave(dt: Float) {
        when (phase) {
            Phase.BREAK -> { breakLeft -= dt; if (breakLeft <= 0f) { spawnWave(); enter(Phase.PLAY) } }
            Phase.PLAY -> if (rocks.isEmpty()) { breakLeft = WAVE_BREAK; enter(Phase.BREAK) }
            Phase.OVER -> Unit
        }
    }

    private fun clearestSpot(): Vec {
        val hazards = rocks + shots.filter { !it.mine } + listOfNotNull(saucer)
        return (listOf(Vec(0.5f, 0.5f)) + matrix(LANES, ROWS, ::Vec)).maxBy { p ->
            hazards.minOfOrNull { hypot(it.x - p.across * w, it.y - p.down * h) - it.reach } ?: Float.MAX_VALUE
        }
    }

    private fun die() {
        lives--
        val spot = clearestSpot()
        ship.x = spot.across * w; ship.y = spot.down * h; ship.vx = 0f; ship.vy = 0f; ship.mx = 0f; ship.my = 0f
        blink = Blink.Up(SAFE_TIME)
        if (lives <= 0) enter(Phase.OVER)
    }

    /** Wraps only once fully off screen, so nothing pops at an edge. */
    private fun wrap(v: Float, size: Float, pad: Float) = (v + pad).mod(size + pad * 2) - pad

    private fun move(b: Body, dt: Float) {
        b.mx = b.vx * dt; b.my = b.vy * dt
        b.x = wrap(b.x + b.mx, w, b.reach); b.y = wrap(b.y + b.my, h, b.reach)
    }

    /** Cheap first pass: could these two have touched during this tick? */
    private fun near(a: Body, b: Body, ra: Float, rb: Float): Boolean {
        val d = ra + rb + hypot(a.mx - b.mx, a.my - b.my)
        val x = a.x - b.x; val y = a.cy - b.cy
        return x * x + y * y <= d * d
    }

    /** Tests the shot's whole path this tick, as seen from the target. */
    private fun shotHits(shot: Body, target: Body, part: Part, turn: Float = 0f): Boolean {
        if (!near(shot, target, shot.r + EDGE, target.reach)) return false
        val x = shot.x - target.x; val y = shot.cy - target.cy
        val px = x - (shot.mx - target.mx); val py = y - (shot.my - target.my)
        val c = cos(turn); val s = sin(turn)
        return part.now.sweptBy(px * c - py * s, px * s + py * c, x, y, shot.r + part.now.pad)
    }

    private fun shotsMeet(a: Body, b: Body): Boolean {
        val x = a.x - b.x; val y = a.y - b.y; val d = a.r + b.r
        return pointSegment(0f, 0f, x - (a.mx - b.mx), y - (a.my - b.my), x, y) <= d * d
    }

    private fun touching(a: Body, part: Part, b: Body, other: Part, turn: Float = 0f) =
        near(a, b, a.reach, b.reach) &&
            meets(part, other, b.x - a.x, b.cy - a.cy, b.mx - a.mx, b.my - a.my, turn)

    private fun shotHitsSaucer(shot: Body, s: Body) = saucerParts.any { shotHits(shot, s, it) }

    private fun saucerTouches(s: Body, b: Body, part: Part) = saucerParts.any { touching(b, part, s, it, if (b === ship) turned else 0f) }

    private fun shotHitsShip(shot: Body) =
        shotHits(shot, ship, hull, turned) || (thrusting && shotHits(shot, ship, flame, turned))

    private fun shipTouchesRock(rock: Body) =
        touching(ship, hull, rock, rock.part, turned) || (thrusting && touching(ship, flame, rock, rock.part, turned))

    private fun shipTouchesSaucer(s: Body) = saucerTouches(s, ship, hull) || (thrusting && saucerTouches(s, ship, flame))

    private fun place(part: Part, shape: Poly, scale: Float, radians: Float) {
        part.now.pts.copyInto(part.was.pts)
        shape.placeInto(part.now, scale, radians, 0f)
    }

    /** Puts the collision shapes exactly where Art draws them. */
    private fun placeShapes() {
        turned = angle - lastAngle
        lastAngle = angle
        place(hull, HULL, 1f, angle)
        val flaming = thrusting
        thrusting = input.thrust
        // An unlit flame is never tested, so skip building its shape.
        if (thrusting) {
            place(flame, flameShape(time), 1f, angle)
            // A flame that has just lit has no earlier position to sweep from.
            if (!flaming) flame.now.pts.copyInto(flame.was.pts)
        }
        val s = saucer ?: return
        val tilt = ufoTilt(s.vy) * TAU / FULL_TURN_DEG
        for (i in saucerParts.indices) {
            val part = saucerParts[i]
            place(part, saucerShapes[i], s.r, tilt)
            if (placedFor !== s) part.now.pts.copyInto(part.was.pts)
        }
        placedFor = s
    }

    private fun add(points: Int) {
        score += points
        if (score >= nextShip) { lives++; nextShip += EXTRA_SHIP }
    }

    private fun split(rock: Body, scored: Boolean) {
        rocks -= rock
        if (scored) add(
            when {
                rock.r > BIG_OVER -> SCORE_ROCK_BIG
                rock.r > MID_OVER -> SCORE_ROCK_MID
                else -> SCORE_ROCK_SMALL
            },
        )
        if (rock.r > ROCK_TINY) repeat(PIECES) {
            rocks += newRock(rock.x, rock.y, bags.pieceVelocity.draw(), rock.r / SHRINK)
        }
    }

    private fun arrive(): Ufo {
        val r = if (score >= SMALL_SAUCER_SCORE) SAUCER_SMALL else bags.saucerSize.draw()
        val (dir, lane, drift) = bags.saucerEntry.draw()
        val x = if (dir > 0) -r * UFO_EXTENT else w + r * UFO_EXTENT
        val body = Body(x, lane * h, dir * SAUCER_SPEED, drift, r)
        body.reach = r * UFO_EXTENT
        return Ufo.Flying(body, FIRST_SHOT)
    }

    private fun stepSaucer(dt: Float) {
        when (val u = ufo) {
            is Ufo.Away -> { u.awayLeft -= dt; if (u.awayLeft <= 0f) ufo = arrive() }
            is Ufo.Flying -> {
                val s = u.body
                val lift = ufoBob(time, s.r)
                s.mx = s.vx * dt; s.my = s.vy * dt + lift - s.lift; s.lift = lift
                s.x += s.mx; s.y = wrap(s.y + s.vy * dt, h, s.r * UFO_EXTENT)
                u.reload -= dt
                if (u.reload <= 0f) {
                    val a = if (s.r == SAUCER_SMALL) atan2(ship.y - s.y, ship.x - s.x) + bags.aimError.draw() else bags.wildShot.draw()
                    shots += Body(s.x, s.y, cos(a) * SAUCER_SHOT_SPEED, sin(a) * SAUCER_SHOT_SPEED, SHOT_R, SAUCER_SHOT_LIFE, false)
                    u.reload = SAUCER_GAP
                }
                val margin = s.r * UFO_EXTENT
                val gone = if (s.vx > 0) s.x > w + margin else s.x < -margin
                if (gone) removeSaucer()
            }
        }
    }

    /** Splits a frame into small ticks so fast objects cannot pass through each other. */
    fun step(dt: Float) {
        if (over) return
        val ticks = ceil(dt / SUB_STEP).toInt().coerceAtLeast(1)
        repeat(ticks) { if (!over) tick(dt / ticks) }
        frame++
    }

    private fun tick(dt: Float) {
        stepJump()
        time += dt
        if (input.left) angle -= TURN * dt
        if (input.right) angle += TURN * dt
        if (input.thrust) { ship.vx += cos(angle) * THRUST * dt; ship.vy += sin(angle) * THRUST * dt }
        val speed = sqrt(ship.vx * ship.vx + ship.vy * ship.vy)
        val keep = exp(-DRAG * dt) * if (speed > MAX_SPEED) MAX_SPEED / speed else 1f
        ship.vx *= keep; ship.vy *= keep
        move(ship, dt)
        stepBlink(dt)
        stepGun(dt)
        for (i in rocks.indices) move(rocks[i], dt)
        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            move(shot, dt); shot.life -= dt
            if (shot.life <= 0f) shots.removeAt(i)
        }
        stepWave(dt)
        stepSaucer(dt)

        placeShapes()

        // Opposing shots cancel out first, so a cancelled shot cannot also score.
        for (i in shots.indices) for (j in i + 1 until shots.size) {
            val a = shots[i]; val b = shots[j]
            if (a.mine != b.mine && a.life > 0f && b.life > 0f && shotsMeet(a, b)) { a.life = 0f; b.life = 0f }
        }
        shots.removeAll { it.life <= 0f }
        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            val rock = rocks.firstOrNull { shotHits(shot, it, it.part) }
            val s = saucer
            if (rock != null) { shots.removeAt(i); split(rock, shot.mine) }
            else if (shot.mine && s != null && shotHitsSaucer(shot, s)) {
                shots.removeAt(i); add(if (s.r == SAUCER_SMALL) SCORE_SAUCER_SMALL else SCORE_SAUCER_BIG); removeSaucer()
            } else if (!shot.mine && exposed && shotHitsShip(shot)) { shots.removeAt(i); die() }
        }
        saucer?.let { s -> rocks.firstOrNull { saucerTouches(s, it, it.part) }?.let { split(it, false); removeSaucer() } }
        if (!exposed) return
        val rock = rocks.firstOrNull { shipTouchesRock(it) }
        val s = saucer
        if (rock != null) { split(rock, true); die() }
        else if (s != null && shipTouchesSaucer(s)) { removeSaucer(); die() }
    }

    private fun removeSaucer() { ufo = Ufo.Away(SAUCER_WAIT) }
}
