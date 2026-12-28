package io.github.nuadyr.spallai

object ShotCollision {
    /** Opposing shots cancel out first, so a cancelled shot cannot also score. */
    fun cancel(shots: MutableList<Shot>) {
        for (i in shots.indices) {
            for (j in i + 1 until shots.size) {
                val a = shots[i]
                val b = shots[j]
                if (a.mine != b.mine && a.life > 0f && b.life > 0f &&
                    meet(
                        a.shotBody,
                        b.shotBody,
                    )
                ) {
                    a.life = 0f
                    b.life = 0f
                }
            }
        }
        shots.removeAll { it.life <= 0f }
    }

    private fun meet(
        a: Body,
        b: Body,
    ): Boolean {
        val x = a.x - b.x
        val y = a.y - b.y
        val d = a.r + b.r
        return pointSegment(0f, 0f, x - (a.mx - b.mx), y - (a.my - b.my), x, y) <= d * d
    }
}
