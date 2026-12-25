package io.github.nuadyr.spallai

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope

object ShotArt {
    fun DrawScope.draw(shots: List<Shot>, scheme: ColorScheme) {
        for (i in shots.indices) {
            val shot = shots[i]
            drawCircle(if (shot.mine) scheme.primary else scheme.tertiary,
                shot.shotBody.r,
                Offset(shot.shotBody.x, shot.shotBody.y))
        }
    }
}
