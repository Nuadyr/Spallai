package io.github.nuadyr.spallai

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform

private const val BLINK_HZ = 8f
private const val BLINK_PHASES = 2

class ShipArt {
    private val hullPath = HULL.toPath()

    fun DrawScope.draw(
        ship: Ship,
        time: Float,
        scheme: ColorScheme,
    ) {
        val blinkLeft = ship.shipHealth.blinkLeft
        // Blinks by dimming rather than vanishing, so the player can still steer it.
        val dim = blinkLeft > 0f && (blinkLeft * BLINK_HZ).toInt() % BLINK_PHASES == 1
        withTransform({
            translate(ship.shipBody.x, ship.shipBody.y)
            rotate(ship.shipMovement.heading * FULL_TURN_DEG / TAU, Offset.Zero)
        }) {
            drawPath(
                hullPath,
                if (dim) scheme.onBackground.copy(alpha = DIM) else scheme.onBackground,
                style = outlineStroke,
            )
            if (ship.shipCollision.flameLit) {
                drawLine(
                    scheme.tertiary,
                    Offset(FLAME_ROOT, 0f),
                    Offset(flameTip(time), 0f),
                    FLAME,
                )
            }
        }
    }
}
