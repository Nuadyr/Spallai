package io.github.nuadyr.spallai

object SaucerMovement {
    fun step(
        saucerBody: Body,
        arena: Arena,
        time: Float,
        dt: Float,
    ) {
        val bob = ufoBob(time, saucerBody.r)
        saucerBody.mx = saucerBody.vx * dt
        saucerBody.my = saucerBody.vy * dt + bob - saucerBody.lift
        saucerBody.lift = bob
        saucerBody.x += saucerBody.mx
        saucerBody.y = arena.wrap(saucerBody.y + saucerBody.vy * dt, arena.h, saucerBody.r * UFO_EXTENT)
    }

    /** True once it has flown off the far side. */
    fun gone(
        saucerBody: Body,
        arena: Arena,
    ): Boolean {
        val margin = saucerBody.r * UFO_EXTENT
        return if (saucerBody.vx > 0) saucerBody.x > arena.w + margin else saucerBody.x < -margin
    }
}
