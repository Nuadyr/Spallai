package io.github.nuadyr.spallai
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private const val LINE = 1.8f
private const val FLAME = 3f
private const val BLINK_HZ = 8f
private const val LIGHTS = 5
private const val LIGHT_HZ = 9f
private const val BOB_RATE = 4f
private const val BOB = 0.08f
private const val TILT = 0.3f
private const val DIM = 0.35f

/** Paths, strokes and brushes are built once, so drawing a frame creates no paths. */
class Art(private val c: ColorScheme) {
    private val line = Stroke(LINE)
    // Saucer is drawn in units of its radius, so stroke widths are divided to match.
    private val bigLine = Stroke(LINE / SAUCER_BIG)
    private val smallLine = Stroke(LINE / SAUCER_SMALL)
    private val metal = Brush.verticalGradient(listOf(c.onSurfaceVariant, c.tertiary, c.secondaryContainer), startY = -0.3f, endY = 0.45f)
    private val disc = Path().apply {
        moveTo(-1.3f, 0.02f)
        cubicTo(-0.8f, -0.45f, 0.8f, -0.45f, 1.3f, 0.02f)
        cubicTo(0.8f, 0.52f, -0.8f, 0.52f, -1.3f, 0.02f)
        close()
    }
    private val dome = Path().apply {
        moveTo(-0.55f, -0.24f)
        cubicTo(-0.5f, -0.95f, 0.5f, -0.95f, 0.55f, -0.24f)
        cubicTo(0.3f, -0.12f, -0.3f, -0.12f, -0.55f, -0.24f)
        close()
    }
    private val hull = Path().apply {
        moveTo(13f, 0f)
        lineTo(11f * cos(2.3f), 11f * sin(2.3f))
        lineTo(-4f, 0f)
        lineTo(11f * cos(2.3f), -11f * sin(2.3f))
        close()
    }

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
        if (!g.over && (g.safe <= 0 || (g.safe * BLINK_HZ).toInt() % 2 == 0)) {
            withTransform({
                translate(g.ship.x, g.ship.y)
                rotate(g.angle * 360f / TAU, Offset.Zero)
            }) {
                drawPath(hull, c.onBackground, style = line)
                if (g.input.thrust) {
                    val tip = -15f - 4f * abs(sin(g.time * 40f))
                    drawLine(c.tertiary, Offset(-6f, 0f), Offset(tip, 0f), FLAME)
                }
            }
        }
    }

    private fun DrawScope.saucer(s: Body, t: Float) {
        val edge = if (s.r == SAUCER_SMALL) smallLine else bigLine
        withTransform({
            translate(s.x, s.y + sin(t * BOB_RATE) * s.r * BOB)
            rotate(s.vy * TILT, Offset.Zero)
            scale(s.r, s.r, Offset.Zero)
        }) {
            // Underside glow
            drawOval(c.tertiary.copy(alpha = DIM + DIM * abs(sin(t * BOB_RATE))), Offset(-0.45f, 0.26f), Size(0.9f, 0.3f))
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
