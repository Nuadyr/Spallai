package io.github.nuadyr.spallai
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Path
import kotlin.math.*
import kotlin.random.Random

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

class Body(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, var life: Float = 0f, val mine: Boolean = true) {
    val outline by lazy {
        Path().apply {
            for (i in 0 until POINTS) {
                val a = i * TAU / POINTS
                val d = r * (JAG_MIN + Random.nextFloat() * JAG_RANGE)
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
    var saucer: Body? = null
        private set
    val input = Input()
    var score by mutableIntStateOf(0)
    var lives by mutableIntStateOf(3)
    var over by mutableStateOf(false)
    var frame by mutableLongStateOf(0L)
    var safe = SAFE_TIME
        private set
    var time = 0f
        private set
    private var wave = 0
    private var pause = 0f
    private var saucerIn = SAUCER_WAIT
    private var saucerFire = 1f
    private var nextShip = EXTRA_SHIP
    private var cooldown = 0f
    private var buffered = 0f

    private fun speed(s: Float) = (Random.nextFloat() * 2 - 1) * s

    /** Remembers a tap so one made during the cooldown is not lost. */
    fun fire() { buffered = FIRE_BUFFER }

    fun jump() {
        if (over) return
        ship.x = Random.nextFloat() * w; ship.y = Random.nextFloat() * h
        ship.vx = 0f; ship.vy = 0f
        if (Random.nextInt(8) == 0) die()
    }

    private fun shoot(dt: Float) {
        cooldown -= dt
        if ((input.fire || buffered > 0f) && cooldown <= 0f && shots.count { it.mine } < MAX_SHOTS) {
            val dx = cos(angle); val dy = sin(angle)
            shots += Body(ship.x + dx * NOSE, ship.y + dy * NOSE, dx * SHOT_SPEED, dy * SHOT_SPEED, SHOT_R, SHOT_LIFE)
            cooldown = FIRE_GAP
            buffered = 0f
        }
        buffered -= dt
    }

    private fun spawnWave() {
        repeat(min(4 + wave * 2, 11)) {
            rocks += Body(0f, Random.nextFloat() * h, speed(50f), speed(50f), ROCK_BIG)
        }
        wave++
    }

    private fun die() {
        lives--
        if (lives <= 0) over = true
        ship.x = w / 2; ship.y = h / 2; ship.vx = 0f; ship.vy = 0f
        safe = SAFE_TIME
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
        if (scored) add(if (rock.r > ROCK_MID * 2) 20 else if (rock.r > ROCK_MID) 50 else 100)
        if (rock.r > ROCK_TINY) repeat(2) {
            rocks += Body(rock.x, rock.y, speed(100f), speed(100f), rock.r / 2)
        }
    }

    private fun stepSaucer(dt: Float) {
        saucerIn -= dt
        if (saucer == null && saucerIn <= 0) {
            val r = if (score >= EXTRA_SHIP || Random.nextInt(4) == 0) SAUCER_SMALL else SAUCER_BIG
            saucer = Body(-r * HIT_HALF_W, Random.nextFloat() * h, 70f, speed(30f), r)
        }
        val s = saucer ?: return
        s.x += s.vx * dt; s.y = wrap(s.y + s.vy * dt, h, s.r)
        saucerFire -= dt
        if (saucerFire <= 0) {
            val a = if (s.r == SAUCER_SMALL) atan2(ship.y - s.y, ship.x - s.x) + speed(0.15f) else speed(TAU / 2)
            shots += Body(s.x, s.y, cos(a) * 220, sin(a) * 220, SHOT_R, 1.4f, false)
            saucerFire = SAUCER_GAP
        }
        if (s.x > w + s.r * HIT_HALF_W) removeSaucer()
    }

    fun step(dt: Float) {
        if (over) return
        time += dt
        if (input.left) angle -= TURN * dt
        if (input.right) angle += TURN * dt
        if (input.thrust) { ship.vx += cos(angle) * THRUST * dt; ship.vy += sin(angle) * THRUST * dt }
        val speed = sqrt(ship.vx * ship.vx + ship.vy * ship.vy)
        val keep = exp(-DRAG * dt) * if (speed > MAX_SPEED) MAX_SPEED / speed else 1f
        ship.vx *= keep; ship.vy *= keep
        move(ship, dt)
        safe -= dt
        shoot(dt)
        for (i in rocks.indices) move(rocks[i], dt)
        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            move(shot, dt); shot.life -= dt
            if (shot.life <= 0) shots.removeAt(i)
        }
        if (rocks.isEmpty()) { pause += dt; if (pause > 1.5f || wave == 0) { spawnWave(); pause = 0f } }
        stepSaucer(dt)

        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            val rock = rocks.firstOrNull { hit(shot, it) }
            val s = saucer
            if (rock != null) { shots.removeAt(i); split(rock, shot.mine) }
            else if (shot.mine && s != null && hitSaucer(s, shot)) {
                shots.removeAt(i); add(if (s.r == SAUCER_SMALL) 1000 else 200); removeSaucer()
            } else if (!shot.mine && safe <= 0 && hit(shot, ship)) { shots.removeAt(i); die() }
        }
        saucer?.let { s -> rocks.firstOrNull { hitSaucer(s, it) }?.let { split(it, false); removeSaucer() } }
        if (safe <= 0) {
            val rock = rocks.firstOrNull { hit(ship, it) }
            val s = saucer
            if (rock != null) { split(rock, true); die() }
            else if (s != null && hitSaucer(s, ship)) { removeSaucer(); die() }
        }
        frame++
    }

    private fun removeSaucer() { saucer = null; saucerIn = SAUCER_WAIT }
}
