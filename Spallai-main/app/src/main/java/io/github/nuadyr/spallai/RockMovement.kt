package io.github.nuadyr.spallai
object RockMovement {
    fun step(rocks: List<Rock>, arena: Arena, dt: Float) {
        for (i in rocks.indices) arena.move(rocks[i].rockBody, dt)
    }
}
