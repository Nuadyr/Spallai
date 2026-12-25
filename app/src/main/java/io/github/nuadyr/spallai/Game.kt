package io.github.nuadyr.spallai
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Path
import kotlin.math.*

val TAU = (2 * PI).toFloat()
const val SAUCER_BIG = 18f
const val SAUCER_SMALL = 11f
private const val SHIP_R = 9f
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
private const val HIT_HALF_W = 1.2f
private const val HIT_HALF_H = 0.6f
private const val ROCK_BIG = 36f
private const val ROCK_MID = 15f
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
private val LANES = listOf(0.125f, 0.375f, 0.625f, 0.875f)
private val ROWS = listOf(0.1f, 0.26f, 0.42f, 0.58f, 0.74f, 0.9f)
private val ROCK_SPEEDS = listOf(30f, 45f, 60f)
private val PIECE_SPEEDS = listOf(60f, 80f, 100f)
private val DRIFTS = listOf(-30f, 0f, 30f)
private val AIM_ERRORS = listOf(-0.15f, -0.075f, 0f, 0.075f, 0.15f)
private val ANGLES = List(HEADINGS) { (it + 0.5f) * TAU / HEADINGS }

enum class Phase { BREAK, PLAY, OVER }
private enum class Side { LEFT, RIGHT, TOP, BOTTOM }
private sealed interface Shield { data object Down : Shield; class Up(var left: Float) : Shield }
private sealed interface Gun { data object Ready : Gun; class Cooling(var left: Float) : Gun }
private sealed interface Ufo { class Away(var left: Float) : Ufo; class Flying(val body: Body, var reload: Float) : Ufo }

private data class Vec(val x: Float, val y: Float)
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


class Body(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, var life: Float = 0f, val mine: Boolean = true, val jag: List<Float> = emptyList()) {
    val outline by lazy {
        Path().apply {
            jag.forEachIndexed { i, j ->
                val a = i * TAU / jag.size
                val d = r * j
                if (i == 0) moveTo(cos(a) * d, sin(a) * d) else lineTo(cos(a) * d, sin(a) * d)
            }
            close()
        }
    }
}

class Input { var left = false; var right = false; var thrust = false; var fire = false }

class Game {
    val w = 400f
    var h = 600f
    val ship = Body(w / 2, h / 2, 0f, 0f, SHIP_R)
    var angle = -TAU / 4
        private set
    val rocks = mutableListOf<Body>()
    val shots = mutableListOf<Body>()
    val input = Input()
    var score by mutableIntStateOf(0)
    var lives by mutableIntStateOf(START_LIVES)
    var phase by mutableStateOf(Phase.BREAK)
        private set
    var frame by mutableLongStateOf(0L)
    var time = 0f
        private set
    private val bags = Bags()
    private var shield: Shield = Shield.Up(SAFE_TIME)
    private var gun: Gun = Gun.Ready
    private var ufo: Ufo = Ufo.Away(SAUCER_WAIT)
    private var wave = 0
    private var breakLeft = 0f
    private var nextShip = EXTRA_SHIP
    private var buffered = 0f
    private var jumpQueued = false

    val over get() = phase == Phase.OVER
    val safe get() = (shield as? Shield.Up)?.left ?: 0f
    val saucer get() = (ufo as? Ufo.Flying)?.body

    /** The only place the phase changes. OVER is final. */
    private fun enter(next: Phase) { if (phase != Phase.OVER) phase = next }

    /** Remembers a tap so one made during the cooldown is not lost. */
    fun fire() { buffered = FIRE_BUFFER }

    fun jump() { jumpQueued = true }

    private fun stepJump() {
        if (!jumpQueued) return
        jumpQueued = false
        val cell = bags.jumpCell.draw()
        ship.x = cell.x * w; ship.y = cell.y * h; ship.vx = 0f; ship.vy = 0f
        if (bags.jumpFatal.draw()) die()
    }

    private fun stepShield(dt: Float) {
        val s = shield as? Shield.Up ?: return
        s.left -= dt
        if (s.left <= 0f) shield = Shield.Down
    }

    private fun stepGun(dt: Float) {
        when (val g = gun) {
            is Gun.Cooling -> { g.left -= dt; if (g.left <= 0f) gun = Gun.Ready }
            Gun.Ready -> if ((input.fire || buffered > 0f) && shots.count { it.mine } < MAX_SHOTS) {
                val dx = cos(angle); val dy = sin(angle)
                shots += Body(ship.x + dx * NOSE, ship.y + dy * NOSE, dx * SHOT_SPEED, dy * SHOT_SPEED, SHOT_R, SHOT_LIFE)
                buffered = 0f
                gun = Gun.Cooling(FIRE_GAP)
            }
        }
        buffered -= dt
    }

    private fun rock(x: Float, y: Float, v: Vec, r: Float) =
        Body(x, y, v.x, v.y, r, jag = List(POINTS) { bags.jag.draw() })

    private fun spawnWave() {
        repeat(min(WAVE_BASE + wave * WAVE_GROWTH, WAVE_CAP)) {
            val (side, at) = bags.rockEdge.draw()
            val x = when (side) { Side.LEFT -> -ROCK_BIG; Side.RIGHT -> w + ROCK_BIG; else -> at * w }
            val y = when (side) { Side.TOP -> -ROCK_BIG; Side.BOTTOM -> h + ROCK_BIG; else -> at * h }
            rocks += rock(x, y, bags.rockVelocity.draw(), ROCK_BIG)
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

    private fun die() {
        lives--
        ship.x = w / 2; ship.y = h / 2; ship.vx = 0f; ship.vy = 0f
        shield = Shield.Up(SAFE_TIME)
        if (lives <= 0) enter(Phase.OVER)
    }

    /** Wraps only once fully off screen, so nothing pops at an edge. */
    private fun wrap(v: Float, size: Float, pad: Float) = (v + pad).mod(size + pad * 2) - pad

    private fun move(b: Body, dt: Float) {
        b.x = wrap(b.x + b.vx * dt, w, b.r); b.y = wrap(b.y + b.vy * dt, h, b.r)
    }

    private fun hit(a: Body, b: Body): Boolean {
        val dx = a.x - b.x; val dy = a.y - b.y; val d = a.r + b.r
        return dx * dx + dy * dy < d * d
    }

    private fun hitSaucer(s: Body, b: Body): Boolean {
        val dx = (s.x - b.x) / (s.r * HIT_HALF_W + b.r)
        val dy = (s.y - b.y) / (s.r * HIT_HALF_H + b.r)
        return dx * dx + dy * dy < 1f
    }

    private fun add(points: Int) {
        score += points
        if (score >= nextShip) { lives++; nextShip += EXTRA_SHIP }
    }

    private fun split(rock: Body, scored: Boolean) {
        rocks -= rock
        if (scored) add(if (rock.r > ROCK_MID * 2) SCORE_ROCK_BIG else if (rock.r > ROCK_MID) SCORE_ROCK_MID else SCORE_ROCK_SMALL)
        if (rock.r > ROCK_TINY) repeat(PIECES) {
            rocks += rock(rock.x, rock.y, bags.pieceVelocity.draw(), rock.r / PIECES)
        }
    }

    private fun arrive(): Ufo {
        val r = if (score >= EXTRA_SHIP) SAUCER_SMALL else bags.saucerSize.draw()
        val (dir, lane, drift) = bags.saucerEntry.draw()
        val x = if (dir > 0) -r * HIT_HALF_W else w + r * HIT_HALF_W
        return Ufo.Flying(Body(x, lane * h, dir * SAUCER_SPEED, drift, r), FIRST_SHOT)
    }

    private fun stepSaucer(dt: Float) {
        when (val u = ufo) {
            is Ufo.Away -> { u.left -= dt; if (u.left <= 0f) ufo = arrive() }
            is Ufo.Flying -> {
                val s = u.body
                s.x += s.vx * dt; s.y = wrap(s.y + s.vy * dt, h, s.r)
                u.reload -= dt
                if (u.reload <= 0f) {
                    val a = if (s.r == SAUCER_SMALL) atan2(ship.y - s.y, ship.x - s.x) + bags.aimError.draw() else bags.wildShot.draw()
                    shots += Body(s.x, s.y, cos(a) * SAUCER_SHOT_SPEED, sin(a) * SAUCER_SHOT_SPEED, SHOT_R, SAUCER_SHOT_LIFE, false)
                    u.reload = SAUCER_GAP
                }
                val margin = s.r * HIT_HALF_W
                if (if (s.vx > 0) s.x > w + margin else s.x < -margin) removeSaucer()
            }
        }
    }

    fun step(dt: Float) {
        if (over) return
        stepJump()
        time += dt
        if (input.left) angle -= TURN * dt
        if (input.right) angle += TURN * dt
        if (input.thrust) { ship.vx += cos(angle) * THRUST * dt; ship.vy += sin(angle) * THRUST * dt }
        val speed = sqrt(ship.vx * ship.vx + ship.vy * ship.vy)
        val keep = exp(-DRAG * dt) * if (speed > MAX_SPEED) MAX_SPEED / speed else 1f
        ship.vx *= keep; ship.vy *= keep
        move(ship, dt)
        stepShield(dt)
        stepGun(dt)
        for (i in rocks.indices) move(rocks[i], dt)
        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            move(shot, dt); shot.life -= dt
            if (shot.life <= 0) shots.removeAt(i)
        }
        stepWave(dt)
        stepSaucer(dt)

        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            val rock = rocks.firstOrNull { hit(shot, it) }
            val s = saucer
            if (rock != null) { shots.removeAt(i); split(rock, shot.mine) }
            else if (shot.mine && s != null && hitSaucer(s, shot)) {
                shots.removeAt(i); add(if (s.r == SAUCER_SMALL) SCORE_SAUCER_SMALL else SCORE_SAUCER_BIG); removeSaucer()
            } else if (!shot.mine && shield == Shield.Down && hit(shot, ship)) { shots.removeAt(i); die() }
        }
        saucer?.let { s -> rocks.firstOrNull { hitSaucer(s, it) }?.let { split(it, false); removeSaucer() } }
        if (shield == Shield.Down) {
            val rock = rocks.firstOrNull { hit(ship, it) }
            val s = saucer
            if (rock != null) { split(rock, true); die() }
            else if (s != null && hitSaucer(s, ship)) { removeSaucer(); die() }
        }
        frame++
    }

    private fun removeSaucer() { ufo = Ufo.Away(SAUCER_WAIT) }
}
