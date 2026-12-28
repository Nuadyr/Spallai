package io.github.nuadyr.spallai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.ceil

private const val SUB_STEP = 1f / 240

enum class Phase { BREAK, PLAY, OVER }

/** Owns the entities and decides what happens when they meet. */
class Game {
    val arena = Arena()
    val ship = Ship(arena.w / 2, arena.h / 2)
    val rocks = mutableListOf<Rock>()
    val shots = mutableListOf<Shot>()
    val rockSpawn = RockSpawn()
    val saucerSpawn = SaucerSpawn()
    val scoreboard = Scoreboard()
    val input = Input()
    private val bags = Bags()
    var phase by mutableStateOf(Phase.BREAK)
        private set
    var frame by mutableLongStateOf(0L)
        private set
    var time = 0f
        private set

    val over get() = phase == Phase.OVER

    /** The only place the phase changes. OVER is final. */
    private fun enter(next: Phase) {
        if (phase != Phase.OVER) {
            phase = next
        }
    }

    fun fire() = ship.shipAttack.buffer()

    fun jump() = ship.shipMovement.queueJump()

    /** Splits a frame into small ticks so fast objects cannot pass through each other. */
    fun step(dt: Float) {
        if (over) {
            return
        }
        val ticks = ceil(dt / SUB_STEP).toInt().coerceAtLeast(1)
        repeat(ticks) { if (!over) tick(dt / ticks) }
        frame++
    }

    private fun tick(dt: Float) {
        if (ship.shipMovement.jump(ship.shipBody, bags, arena)) {
            die()
        }
        time += dt
        ship.shipMovement.steer(ship.shipBody, input, arena, dt)
        ship.shipHealth.step(dt)
        ship.shipAttack.step(dt, ship.shipBody, ship.shipMovement.heading, input, shots)
        RockMovement.step(rocks, arena, dt)
        ShotMovement.step(shots, arena, dt)
        rockSpawn.step(dt, phase, rocks, bags, arena)?.let(::enter)
        stepSaucer(dt)

        ship.shipCollision.place(ship.shipMovement.heading, input.thrust, time)
        saucerSpawn.saucer?.let { it.saucerCollision.place(it.saucerBody) }

        ShotCollision.cancel(shots)
        resolveShots()
        resolveSaucerCrash()
        resolveShipCrash()
        resolveRockCrashes()
    }

    private fun stepSaucer(dt: Float) {
        val saucer = saucerSpawn.saucer ?: return saucerSpawn.await(dt, scoreboard.score, bags, arena)
        SaucerMovement.step(saucer.saucerBody, arena, time, dt)
        saucer.saucerAttack.step(dt, saucer, ship.shipBody, bags, shots)
        if (SaucerMovement.gone(saucer.saucerBody, arena)) {
            saucerSpawn.remove()
        }
    }

    private fun resolveShots() {
        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            val bullet = shot.shotBody
            val rock = rocks.firstOrNull { RockCollision.hitByShot(bullet, it) }
            val saucer = saucerSpawn.saucer
            if (rock != null) {
                shots.removeAt(i)
                breakRock(rock, shot.mine)
            } else if (shot.mine && saucer != null && saucer.saucerCollision.hitByShot(bullet, saucer.saucerBody)) {
                shots.removeAt(i)
                award(saucer.bounty)
                saucerSpawn.remove()
            } else if (!shot.mine && ship.shipHealth.exposed && ship.shipCollision.hitByShot(bullet, ship.shipBody)) {
                shots.removeAt(i)
                die()
            }
        }
    }

    private fun resolveSaucerCrash() {
        val saucer = saucerSpawn.saucer ?: return
        val rock =
            rocks.firstOrNull {
                saucer.saucerCollision.touches(
                    saucer.saucerBody,
                    it.rockBody,
                    it.rockPart,
                )
            } ?: return
        breakRock(rock, false)
        saucerSpawn.remove()
    }

    private fun resolveShipCrash() {
        if (!ship.shipHealth.exposed) {
            return
        }
        val rock = rocks.firstOrNull { ship.shipCollision.hitsRock(ship.shipBody, it) }
        val saucer = saucerSpawn.saucer
        if (rock != null) {
            breakRock(rock, true)
            die()
        } else if (saucer != null && ship.shipCollision.hitsSaucer(ship.shipBody, saucer)) {
            saucerSpawn.remove()
            die()
        }
    }

    private fun resolveRockCrashes() {
        RockCrash.resolve(rocks, arena)
        for (i in rocks.lastIndex downTo 0) {
            if (rocks[i].broken) breakRock(rocks[i], false)
        }
    }

    private fun breakRock(
        rock: Rock,
        scored: Boolean,
    ) {
        if (scored) {
            award(RockSplit.points(rock))
        }
        RockSplit.split(rock, rocks, rockSpawn, bags)
    }

    private fun award(points: Int) {
        if (scoreboard.add(points)) {
            ship.shipHealth.gain()
        }
    }

    private fun die() {
        val last = ship.shipHealth.lose()
        val hazards =
            rocks.map { it.rockBody } + shots.filter { !it.mine }.map { it.shotBody } +
                listOfNotNull(saucerSpawn.saucer?.saucerBody)
        ship.shipMovement.respawn(ship.shipBody, hazards, arena)
        if (last) {
            enter(Phase.OVER)
        }
    }
}
