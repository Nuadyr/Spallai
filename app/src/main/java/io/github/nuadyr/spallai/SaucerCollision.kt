package io.github.nuadyr.spallai

class SaucerCollision {
    private val saucerShapes = listOf(DISC, DOME, GLOW)
    private val saucerParts = saucerShapes.map(::twinPart)
    private var placed = false

    /** Puts the collision shapes exactly where SaucerArt draws them. */
    fun place(saucerBody: Body) {
        val tilt = ufoTilt(saucerBody.vy) * TAU / FULL_TURN_DEG
        for (i in saucerParts.indices) {
            val part = saucerParts[i]
            part.moveTo(saucerShapes[i], saucerBody.r, tilt)
            if (!placed) {
                part.now.pts.copyInto(part.was.pts)
            }
        }
        placed = true
    }

    fun hitByShot(
        bullet: Body,
        saucerBody: Body,
    ) = saucerParts.any { shotHits(bullet, saucerBody, it) }

    fun touches(
        saucerBody: Body,
        other: Body,
        otherPart: Part,
        turn: Float = 0f,
    ) = saucerParts.any { touching(other, otherPart, saucerBody, it, turn) }
}
