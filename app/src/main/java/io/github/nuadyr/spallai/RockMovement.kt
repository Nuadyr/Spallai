package io.github.nuadyr.spallai

object RockMovement {
    fun step(
        rocks: List<Rock>,
        arena: Arena,
        dt: Float,
    ) {
        for (rock in rocks) {
            arena.move(rock.rockBody, dt)
        }
    }
}
