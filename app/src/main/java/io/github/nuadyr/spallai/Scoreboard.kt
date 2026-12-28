package io.github.nuadyr.spallai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

private const val EXTRA_SHIP = 10_000

class Scoreboard {
    var score by mutableIntStateOf(0)
        private set
    private var nextShip = EXTRA_SHIP

    /** True when these points earn another ship. */
    fun add(points: Int): Boolean {
        score += points
        if (score < nextShip) {
            return false
        }
        nextShip += EXTRA_SHIP
        return true
    }
}
