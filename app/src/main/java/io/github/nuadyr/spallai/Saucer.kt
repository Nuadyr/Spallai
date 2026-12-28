package io.github.nuadyr.spallai

const val SAUCER_BIG = 18f
const val SAUCER_SMALL = 11f
const val UFO_EXTENT = 1.4f
private const val SCORE_SAUCER_BIG = 200
private const val SCORE_SAUCER_SMALL = 1000

class Saucer(
    val saucerBody: Body,
) {
    val saucerAttack = SaucerAttack()
    val saucerCollision = SaucerCollision()
    val small get() = saucerBody.r == SAUCER_SMALL
    val bounty get() = if (small) SCORE_SAUCER_SMALL else SCORE_SAUCER_BIG
}
