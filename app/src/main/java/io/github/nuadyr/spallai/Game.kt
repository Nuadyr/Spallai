package io.github.nuadyr.spallai
import androidx.compose.runtime.*
import kotlin.math.*
import kotlin.random.Random

class Body(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, var life: Float = 0f, val mine: Boolean = true) {
    val jag = List(10) { 0.7f + Random.nextFloat() * 0.35f }
}

class Input { var left = false; var right = false; var thrust = false }

class Game {
    val w = 400f
    var h = 600f
    val ship = Body(200f, 300f, 0f, 0f, 9f)
    var angle = -PI.toFloat() / 2
    val rocks = mutableListOf<Body>()
    val shots = mutableListOf<Body>()
    var saucer: Body? = null
    val input = Input()
    var score by mutableIntStateOf(0)
    var lives by mutableIntStateOf(3)
    var over by mutableStateOf(false)
    var frame by mutableLongStateOf(0L)
    var safe = 2f
        private set
    private var wave = 0
    private var pause = 0f
    private var saucerIn = 15f
    private var saucerFire = 1f
    private var nextShip = 10_000

    private fun speed(s: Float) = (Random.nextFloat() * 2 - 1) * s

    private fun spawnWave() {
        repeat(min(4 + wave * 2, 11)) {
            rocks += Body(0f, Random.nextFloat() * h, speed(50f), speed(50f), 36f)
        }
        wave++
    }

    fun fire() {
        if (over || shots.count { it.mine } >= 4) return
        val dx = cos(angle); val dy = sin(angle)
        shots += Body(ship.x + dx * 12, ship.y + dy * 12, dx * 360, dy * 360, 2f, 0.9f)
    }

    fun jump() {
        if (over) return
        ship.x = Random.nextFloat() * w; ship.y = Random.nextFloat() * h
        ship.vx = 0f; ship.vy = 0f
        if (Random.nextInt(8) == 0) die()
    }

    private fun die() {
        lives--
        if (lives <= 0) over = true
        ship.x = w / 2; ship.y = h / 2; ship.vx = 0f; ship.vy = 0f
        safe = 2f
    }

    private fun move(b: Body, dt: Float) {
        b.x = (b.x + b.vx * dt).mod(w); b.y = (b.y + b.vy * dt).mod(h)
    }

    private fun hit(a: Body, b: Body) = hypot(a.x - b.x, a.y - b.y) < a.r + b.r

    private fun add(points: Int) {
        score += points
        if (score >= nextShip) { lives++; nextShip += 10_000 }
    }

    private fun split(rock: Body, scored: Boolean) {
        rocks -= rock
        if (scored) add(if (rock.r > 30) 20 else if (rock.r > 15) 50 else 100)
        if (rock.r > 10) repeat(2) {
            rocks += Body(rock.x, rock.y, speed(100f), speed(100f), rock.r / 2)
        }
    }

    fun step(dt: Float) {
        if (over) return
        if (input.left) angle -= 4f * dt
        if (input.right) angle += 4f * dt
        if (input.thrust) { ship.vx += cos(angle) * 220 * dt; ship.vy += sin(angle) * 220 * dt }
        ship.vx *= 1 - 0.5f * dt; ship.vy *= 1 - 0.5f * dt
        move(ship, dt)
        safe -= dt
        rocks.forEach { move(it, dt) }
        shots.forEach { move(it, dt); it.life -= dt }
        shots.removeAll { it.life <= 0 }

        if (rocks.isEmpty()) { pause += dt; if (pause > 1.5f || wave == 0) { spawnWave(); pause = 0f } }

        saucerIn -= dt
        if (saucer == null && saucerIn <= 0) {
            val small = score >= 10_000 || Random.nextInt(4) == 0
            saucer = Body(0f, Random.nextFloat() * h, 70f, speed(30f), if (small) 8f else 15f)
        }
        saucer?.let { s ->
            s.x += s.vx * dt; s.y = (s.y + s.vy * dt).mod(h)
            saucerFire -= dt
            if (saucerFire <= 0) {
                val a = if (s.r < 10) atan2(ship.y - s.y, ship.x - s.x) + speed(0.15f) else speed(PI.toFloat())
                shots += Body(s.x, s.y, cos(a) * 220, sin(a) * 220, 2f, 1.4f, false)
                saucerFire = 1.2f
            }
            if (s.x > w) removeSaucer()
        }

        for (shot in shots.toList()) {
            val rock = rocks.firstOrNull { hit(shot, it) }
            val s = saucer
            if (rock != null) { shots -= shot; split(rock, shot.mine) }
            else if (shot.mine && s != null && hit(shot, s)) {
                shots -= shot; add(if (s.r < 10) 1000 else 200); removeSaucer()
            } else if (!shot.mine && safe <= 0 && hit(shot, ship)) { shots -= shot; die() }
        }
        saucer?.let { s -> rocks.firstOrNull { hit(s, it) }?.let { split(it, false); removeSaucer() } }
        if (safe <= 0) {
            val rock = rocks.firstOrNull { hit(ship, it) }
            val s = saucer
            if (rock != null) { split(rock, true); die() }
            else if (s != null && hit(ship, s)) { removeSaucer(); die() }
        }
        frame++
    }

    private fun removeSaucer() { saucer = null; saucerIn = 15f }
}
