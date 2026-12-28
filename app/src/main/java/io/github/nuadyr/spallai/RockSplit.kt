package io.github.nuadyr.spallai

/** Rocks above these radii score as big or mid; anything smaller is a small one. */
private const val BIG_OVER = 30f
private const val MID_OVER = 15f
private const val SPLIT_OVER = 10f
private const val SHRINK = 2f
private const val PIECES = 2
private const val SCORE_ROCK_BIG = 20
private const val SCORE_ROCK_MID = 50
private const val SCORE_ROCK_SMALL = 100

object RockSplit {
    fun points(rock: Rock) =
        when {
            rock.rockBody.r > BIG_OVER -> SCORE_ROCK_BIG
            rock.rockBody.r > MID_OVER -> SCORE_ROCK_MID
            else -> SCORE_ROCK_SMALL
        }

    fun split(
        rock: Rock,
        rocks: MutableList<Rock>,
        rockSpawn: RockSpawn,
        bags: Bags,
    ) {
        rocks -= rock
        val parent = rock.rockBody
        if (parent.r > SPLIT_OVER) {
            repeat(PIECES) {
                rocks += rockSpawn.newRock(parent.x, parent.y, bags.pieceVelocity.draw(), parent.r / SHRINK, bags)
            }
        }
    }
}
