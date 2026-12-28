package io.github.nuadyr.spallai

import androidx.compose.ui.graphics.Path
import kotlin.math.hypot

class Rock(val rockBody: Body) {
    /** Speed it was made with, before any bounce. */
    val baseSpeed = hypot(rockBody.vx, rockBody.vy)
    var boosts = 0
    /** False until first clear of other rocks, so the pieces of a split do not break each other. */
    var solid = false
    var broken = false
    /** Rocks still in contact since the last crash with them. */
    val held = mutableSetOf<Rock>()
    private val across = List(rockBody.shape.size) { rockBody.shape.pts[it * 2] }
    private val down = List(rockBody.shape.size) { rockBody.shape.pts[it * 2 + 1] }
    /** Outline edges, measured from the centre. */
    val left = across.min() - EDGE
    val right = across.max() + EDGE
    val top = down.min() - EDGE
    val bottom = down.max() + EDGE
    val rockPart by lazy { Part(rockBody.shape, rockBody.shape) }
    val rockOutline by lazy {
        val shape = rockBody.shape
        Path().apply {
            for (i in 0 until shape.size) {
                if (i == 0) moveTo(shape.pts[0], shape.pts[1]) else lineTo(shape.pts[i * 2], shape.pts[i * 2 + 1])
            }
            close()
        }
    }
}
