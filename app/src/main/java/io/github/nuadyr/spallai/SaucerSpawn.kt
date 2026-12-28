package io.github.nuadyr.spallai

private const val SAUCER_WAIT = 15f
private const val SAUCER_SPEED = 70f
private const val SMALL_SAUCER_SCORE = 10_000

private sealed interface Ufo {
    class Away(
        var awayLeft: Float,
    ) : Ufo

    class Flying(
        val craft: Saucer,
    ) : Ufo
}

class SaucerSpawn {
    private var ufo: Ufo = Ufo.Away(SAUCER_WAIT)

    val saucer get() = (ufo as? Ufo.Flying)?.craft

    fun remove() {
        ufo = Ufo.Away(SAUCER_WAIT)
    }

    /** Counts down while the sky is empty, then sends in the next saucer. */
    fun await(
        dt: Float,
        score: Int,
        bags: Bags,
        arena: Arena,
    ) {
        val u = ufo as? Ufo.Away ?: return
        u.awayLeft -= dt
        if (u.awayLeft <= 0f) {
            ufo = Ufo.Flying(arrive(score, bags, arena))
        }
    }

    private fun arrive(
        score: Int,
        bags: Bags,
        arena: Arena,
    ): Saucer {
        val r = if (score >= SMALL_SAUCER_SCORE) SAUCER_SMALL else bags.saucerSize.draw()
        val (dir, lane, drift) = bags.saucerEntry.draw()
        val x = if (dir > 0) -r * UFO_EXTENT else arena.w + r * UFO_EXTENT
        val body = Body(x, lane * arena.h, dir * SAUCER_SPEED, drift, r, reach = r * UFO_EXTENT)
        return Saucer(body)
    }
}
