package io.github.nuadyr.spallai

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate

object RockArt {
    fun DrawScope.draw(
        rocks: List<Rock>,
        scheme: ColorScheme,
    ) {
        for (rock in rocks) {
            translate(
                rock.rockBody.x,
                rock.rockBody.y,
            ) {
                drawPath(
                    rock.rockOutline,
                    scheme.onSurfaceVariant,
                    style = outlineStroke,
                )
            }
        }
    }
}
