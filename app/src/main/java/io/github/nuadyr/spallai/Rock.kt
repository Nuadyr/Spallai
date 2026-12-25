package io.github.nuadyr.spallai

import androidx.compose.ui.graphics.Path

class Rock(val rockBody: Body) {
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
