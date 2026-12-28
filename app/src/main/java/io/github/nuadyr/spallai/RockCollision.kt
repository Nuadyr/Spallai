package io.github.nuadyr.spallai

object RockCollision {
    fun hitByShot(
        bullet: Body,
        rock: Rock,
    ) = shotHits(bullet, rock.rockBody, rock.rockPart)
}
