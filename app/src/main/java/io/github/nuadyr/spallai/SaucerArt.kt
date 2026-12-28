package io.github.nuadyr.spallai

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.sin

private const val LIGHTS = 5
private const val LIGHT_HZ = 9f
private const val METAL_TOP = -0.3f
private const val METAL_BOTTOM = 0.45f
private const val GLINT_START = 190f
private const val GLINT_SWEEP = 70f
private val glintCorner = Offset(-0.36f, -0.68f)
private val glintSize = Size(0.6f, 0.5f)
private const val LIGHT_FIRST_X = -0.84f
private const val LIGHT_SPACING = 0.42f
private const val LIGHT_Y = 0.14f
private const val LIGHT_SAG = 0.08f
private const val LIGHT_R = 0.09f

class SaucerArt(
    palette: ColorScheme,
) {
    // Drawn in units of its radius, so stroke widths are divided to match.
    private val bigLine = Stroke(LINE / SAUCER_BIG, join = StrokeJoin.Round)
    private val smallLine = Stroke(LINE / SAUCER_SMALL, join = StrokeJoin.Round)
    private val metal =
        Brush.verticalGradient(
            listOf(
                palette.onSurfaceVariant,
                palette.tertiary,
                palette.secondaryContainer,
            ),
            startY = METAL_TOP,
            endY = METAL_BOTTOM,
        )
    private val discPath = DISC.toPath()
    private val domePath = DOME.toPath()
    private val glowPath = GLOW.toPath()

    fun DrawScope.draw(
        saucer: Saucer,
        t: Float,
        scheme: ColorScheme,
    ) {
        val craft = saucer.saucerBody
        val edge = if (saucer.small) smallLine else bigLine
        withTransform({
            translate(craft.x, craft.cy)
            rotate(ufoTilt(craft.vy), Offset.Zero)
            scale(craft.r, craft.r, Offset.Zero)
        }) {
            // Underside glow
            drawPath(glowPath, scheme.tertiary.copy(alpha = DIM + DIM * abs(sin(t * BOB_RATE))))
            drawPath(discPath, metal)
            drawPath(discPath, scheme.onBackground, style = edge)
            drawPath(domePath, scheme.primaryContainer)
            drawPath(domePath, scheme.onBackground, style = edge)
            // Glass highlight
            drawArc(scheme.onPrimaryContainer, GLINT_START, GLINT_SWEEP, false, glintCorner, glintSize, style = edge)
            // Chasing rim lights
            val lit = (t * LIGHT_HZ).toInt() % LIGHTS
            for (i in 0 until LIGHTS) {
                val x = LIGHT_FIRST_X + i * LIGHT_SPACING
                val y = LIGHT_Y - x * x * LIGHT_SAG
                drawCircle(
                    if (i == lit) scheme.onBackground else scheme.onBackground.copy(alpha = DIM),
                    LIGHT_R,
                    Offset(x, y),
                )
            }
        }
    }
}
