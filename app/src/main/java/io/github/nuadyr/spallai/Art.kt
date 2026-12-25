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

/** Paths, strokes and brushes are built once, so drawing a frame creates no paths. */
class Art(private val c: ColorScheme) {
    private val line = Stroke(LINE, join = StrokeJoin.Round)
    // Saucer is drawn in units of its radius, so stroke widths are divided to match.
    private val bigLine = Stroke(LINE / SAUCER_BIG, join = StrokeJoin.Round)
    private val smallLine = Stroke(LINE / SAUCER_SMALL, join = StrokeJoin.Round)
    private val metal = Brush.verticalGradient(listOf(c.onSurfaceVariant, c.tertiary, c.secondaryContainer), startY = -0.3f, endY = 0.45f)
    private fun Poly.path() = Path().also { p ->
        p.moveTo(pts[0], pts[1])
        for (i in 1 until size) p.lineTo(pts[i * 2], pts[i * 2 + 1])
        p.close()
    }
    private val disc = DISC.path()
    private val dome = DOME.path()
    private val hull = HULL.path()
    private val glow = GLOW.path()

    fun DrawScope.scene(g: Game) {
        for (i in g.rocks.indices) {
            val r = g.rocks[i]
            translate(r.x, r.y) { drawPath(r.outline, c.onSurfaceVariant, style = line) }
        }
        for (i in g.shots.indices) {
            val s = g.shots[i]
            drawCircle(if (s.mine) c.primary else c.tertiary, s.r, Offset(s.x, s.y))
        }
        g.saucer?.let { saucer(it, g.time) }
        if (!g.over) {
            // Blinks by dimming: the ship is solid, so it stays visible.
            val dim = g.blinkLeft > 0 && (g.blinkLeft * BLINK_HZ).toInt() % 2 == 1
            withTransform({
                translate(g.ship.x, g.ship.y)
                rotate(g.angle * 360f / TAU, Offset.Zero)
            }) {
                drawPath(hull, if (dim) c.onBackground.copy(alpha = DIM) else c.onBackground, style = line)
                if (g.thrusting) drawLine(c.tertiary, Offset(FLAME_ROOT, 0f), Offset(flameTip(g.time), 0f), FLAME)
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
            drawPath(glow, c.tertiary.copy(alpha = DIM + DIM * abs(sin(t * BOB_RATE))))
            drawPath(disc, metal)
            drawPath(disc, c.onBackground, style = edge)
            drawPath(dome, c.primaryContainer)
            drawPath(dome, c.onBackground, style = edge)
            // Glass highlight
            drawArc(c.onPrimaryContainer, 190f, 70f, false, Offset(-0.36f, -0.68f), Size(0.6f, 0.5f), style = edge)
            // Chasing rim lights
            val lit = (t * LIGHT_HZ).toInt() % LIGHTS
            for (i in 0 until LIGHTS) {
                val x = -0.84f + i * 0.42f
                val y = 0.14f - x * x * 0.08f
                drawCircle(if (i == lit) c.onBackground else c.onBackground.copy(alpha = DIM), 0.09f, Offset(x, y))
            }
        }
    }
}
