package io.github.nuadyr.spallai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

private const val START_LIVES = 3
private const val SAFE_TIME = 2f

private sealed interface Blink {
    data object Down : Blink

    class Up(
        var safeLeft: Float,
    ) : Blink
}

class ShipHealth {
    var lives by mutableIntStateOf(START_LIVES)
        private set
    private var blink: Blink = Blink.Up(SAFE_TIME)

    val blinkLeft get() = (blink as? Blink.Up)?.safeLeft ?: 0f

    /** Nothing can hit the ship while it is blinking. */
    val exposed get() = blink == Blink.Down

    fun gain() {
        lives++
    }

    /** Takes a life and starts blinking. True if that was the last one. */
    fun lose(): Boolean {
        lives--
        blink = Blink.Up(SAFE_TIME)
        return lives <= 0
    }

    fun step(dt: Float) {
        val s = blink as? Blink.Up ?: return
        s.safeLeft -= dt
        if (s.safeLeft <= 0f) {
            blink = Blink.Down
        }
    }
}
