package io.github.nuadyr.spallai

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val SAUCER_GAP = 1.2f
private const val FIRST_SHOT = 1f
private const val SAUCER_SHOT_SPEED = 220f
private const val SAUCER_SHOT_LIFE = 1.4f

class SaucerAttack {
    private var reload = FIRST_SHOT

    fun step(
        dt: Float,
        saucer: Saucer,
        target: Body,
        bags: Bags,
        shots: MutableList<Shot>,
    ) {
        reload -= dt
        if (reload > 0f) {
            return
        }
        val from = saucer.saucerBody
        // The small saucer aims at the ship; the big one fires anywhere.
        val a =
            if (saucer.small) {
                atan2(
                    target.y - from.y,
                    target.x - from.x,
                ) + bags.aimError.draw()
            } else {
                bags.wildShot.draw()
            }
        shots +=
            Shot(
                Body(from.x, from.y, cos(a) * SAUCER_SHOT_SPEED, sin(a) * SAUCER_SHOT_SPEED, SHOT_R),
                SAUCER_SHOT_LIFE,
                false,
            )
        reload = SAUCER_GAP
    }
}
