package io.github.nuadyr.spallai
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private const val BLINK_HZ = 8f
private const val LIGHTS = 5
private const val LIGHT_HZ = 9f
private const val DIM = 0.35f
private const val BLINK_PHASES = 2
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

/** Paths, strokes and brushes are built once, so drawing a frame creates no paths. */
class Art(private val scheme: ColorScheme) {
    private val line = Stroke(LINE, join = StrokeJoin.Round)
    // Saucer is drawn in units of its radius, so stroke widths are divided to match.
    private val bigLine = Stroke(LINE / SAUCER_BIG, join = StrokeJoin.Round)
    private val smallLine = Stroke(LINE / SAUCER_SMALL, join = StrokeJoin.Round)
    private val metal = Brush.verticalGradient(listOf(scheme.onSurfaceVariant, scheme.tertiary, scheme.secondaryContainer), startY = METAL_TOP, endY = METAL_BOTTOM)
    private fun Poly.path() = Path().also { p ->
        p.moveTo(pts[0], pts[1])
        for (i in 1 until size) p.lineTo(pts[i * 2], pts[i * 2 + 1])
        p.close()
    }
    private val discPath = DISC.path()
    private val domePath = DOME.path()
    private val hullPath = HULL.path()
    private val glowPath = GLOW.path()

    fun DrawScope.scene(g: Game) {
        for (i in g.rocks.indices) {
            val rock = g.rocks[i]
            translate(rock.x, rock.y) { drawPath(rock.outline, scheme.onSurfaceVariant, style = line) }
        }
        for (i in g.shots.indices) {
            val shot = g.shots[i]
            drawCircle(if (shot.mine) scheme.primary else scheme.tertiary, shot.r, Offset(shot.x, shot.y))
        }
        g.saucer?.let { saucer(it, g.time) }
        if (!g.over) {
            // Blinks by dimming rather than vanishing, so the player can still steer it.
            val dim = g.blinkLeft > 0f && (g.blinkLeft * BLINK_HZ).toInt() % BLINK_PHASES == 1
            withTransform({
                translate(g.ship.x, g.ship.y)
                rotate(g.angle * FULL_TURN_DEG / TAU, Offset.Zero)
            }) {
                drawPath(hullPath, if (dim) scheme.onBackground.copy(alpha = DIM) else scheme.onBackground, style = line)
                if (g.thrusting) drawLine(scheme.tertiary, Offset(FLAME_ROOT, 0f), Offset(flameTip(g.time), 0f), FLAME)
            }
        }
    }

    private fun DrawScope.saucer(s: Body, t: Float) {
        val edge = if (s.r == SAUCER_SMALL) smallLine else bigLine
        withTransform({
            translate(s.x, s.cy)
            rotate(ufoTilt(s.vy), Offset.Zero)
            scale(s.r, s.r, Offset.Zero)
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
                drawCircle(if (i == lit) scheme.onBackground else scheme.onBackground.copy(alpha = DIM), LIGHT_R, Offset(x, y))
            }
        }
    }
}
