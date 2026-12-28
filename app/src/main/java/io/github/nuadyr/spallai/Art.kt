package io.github.nuadyr.spallai

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

const val DIM = 0.35f
val outlineStroke = Stroke(LINE, join = StrokeJoin.Round)

fun Poly.toPath() =
    Path().also { p ->
        p.moveTo(xAt(0), yAt(0))
        for (i in 1 until size) {
            p.lineTo(xAt(i), yAt(i))
        }
        p.close()
    }

/** Paths, strokes and brushes are built once, so drawing a frame creates no paths. */
class Art(
    private val scheme: ColorScheme,
) {
    private val shipArt = ShipArt()
    private val saucerArt = SaucerArt(scheme)

    fun DrawScope.scene(g: Game) {
        with(RockArt) { draw(g.rocks, scheme) }
        with(ShotArt) { draw(g.shots, scheme) }
        g.saucerSpawn.saucer?.let { with(saucerArt) { draw(it, g.time, scheme) } }
        if (!g.over) {
            with(shipArt) { draw(g.ship, g.time, scheme) }
        }
    }
}
