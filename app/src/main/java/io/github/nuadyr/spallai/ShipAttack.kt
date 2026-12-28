package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.sin

private const val SHOT_SPEED = 400f
private const val SHOT_LIFE = 0.85f
private const val NOSE = 12f
private const val MAX_SHOTS = 6
private const val FIRE_GAP = 0.17f
private const val FIRE_BUFFER = 0.15f

private sealed interface Gun {
    data object Ready : Gun

    class Cooling(
        var cooldownLeft: Float,
    ) : Gun
}

class ShipAttack {
    private var gun: Gun = Gun.Ready
    private var buffered = 0f

    /** Remembers a tap so one made during the cooldown is not lost. */
    fun buffer() {
        buffered = FIRE_BUFFER
    }

    fun step(
        dt: Float,
        shipBody: Body,
        heading: Float,
        pad: Input,
        shots: MutableList<Shot>,
    ) {
        when (val g = gun) {
            is Gun.Cooling -> {
                g.cooldownLeft -= dt
                if (g.cooldownLeft <= 0f) {
                    gun = Gun.Ready
                }
            }

            Gun.Ready -> {
                if ((pad.fire || buffered > 0f) && shots.count { it.mine } < MAX_SHOTS) {
                    val dx = cos(heading)
                    val dy = sin(heading)
                    val bullet =
                        Body(
                            shipBody.x + dx * NOSE,
                            shipBody.y + dy * NOSE,
                            dx * SHOT_SPEED,
                            dy * SHOT_SPEED,
                            SHOT_R,
                        )
                    shots += Shot(bullet, SHOT_LIFE, true)
                    buffered = 0f
                    gun = Gun.Cooling(FIRE_GAP)
                }
            }
        }
        buffered -= dt
    }
}
