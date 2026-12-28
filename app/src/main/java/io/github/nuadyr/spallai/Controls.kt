package io.github.nuadyr.spallai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private const val PAD_LEFT = 0
private const val PAD_RIGHT = 1
private const val PAD_JUMP = 2
private const val PAD_THRUST = 3
private const val PAD_FIRE = 4
private val labels = intArrayOf(R.string.left, R.string.right, R.string.jump, R.string.thrust, R.string.fire)
private val padHeight = 80.dp
private val padGap = 8.dp

/** One touch surface for all buttons: a thumb can slide or drift without dropping input. */
@Composable
fun Controls(g: Game) {
    var held by remember(g) { mutableIntStateOf(0) }
    Row(
        Modifier.fillMaxWidth().padding(padGap).height(padHeight).pointerInput(g) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    var next = 0
                    for (change in event.changes) {
                        if (change.pressed) {
                            val i = (change.position.x * labels.size / size.width).toInt().coerceIn(0, labels.lastIndex)
                            next = next or (1 shl i)
                            // Jump is tap only, so sliding across it cannot trigger it.
                            if (i == PAD_JUMP && change.changedToDown()) {
                                g.jump()
                            }
                        }
                        change.consume()
                    }

                    fun on(i: Int) = next and (1 shl i) != 0
                    g.input.left = on(PAD_LEFT)
                    g.input.right = on(PAD_RIGHT)
                    g.input.thrust = on(PAD_THRUST)
                    g.input.fire = on(PAD_FIRE)
                    if (on(PAD_FIRE) && held and (1 shl PAD_FIRE) == 0) {
                        g.fire()
                    }
                    held = next
                }
            }
        },
        Arrangement.spacedBy(padGap),
    ) {
        val colors = MaterialTheme.colorScheme
        labels.forEachIndexed { i, label ->
            val down = held and (1 shl i) != 0
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.large)
                    .background(if (down) colors.primaryContainer else colors.secondaryContainer),
                Alignment.Center,
            ) {
                Text(
                    stringResource(label),
                    color = if (down) colors.onPrimaryContainer else colors.onSecondaryContainer,
                )
            }
        }
    }
}
