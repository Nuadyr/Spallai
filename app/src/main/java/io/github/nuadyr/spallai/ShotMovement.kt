package io.github.nuadyr.spallai

object ShotMovement {
    /** Flies every shot and drops the ones that have run out. */
    fun step(
        shots: MutableList<Shot>,
        arena: Arena,
        dt: Float,
    ) {
        for (i in shots.lastIndex downTo 0) {
            val shot = shots[i]
            arena.move(shot.shotBody, dt)
            shot.life -= dt
            if (shot.life <= 0f) {
                shots.removeAt(i)
            }
        }
    }
}
