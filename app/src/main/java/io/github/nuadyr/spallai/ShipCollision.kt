package io.github.nuadyr.spallai

class ShipCollision {
    private val hullPart = twinPart(HULL)
    private val flamePart = twinPart(flameShape(0f))
    private var turned = 0f
    private var lastHeading = NOSE_UP
    var flameLit = false
        private set

    /** Puts the collision shapes exactly where ShipArt draws them. */
    fun place(
        heading: Float,
        thrusting: Boolean,
        time: Float,
    ) {
        turned = heading - lastHeading
        lastHeading = heading
        hullPart.moveTo(HULL, 1f, heading)
        val wasLit = flameLit
        flameLit = thrusting
        // An unlit flame is never tested, so skip building its shape.
        if (flameLit) {
            flamePart.moveTo(flameShape(time), 1f, heading)
            // A flame that has just lit has no earlier position to sweep from.
            if (!wasLit) {
                flamePart.now.pts.copyInto(flamePart.was.pts)
            }
        }
    }

    fun hitByShot(
        bullet: Body,
        shipBody: Body,
    ) = shotHits(bullet, shipBody, hullPart, turned) || (flameLit && shotHits(bullet, shipBody, flamePart, turned))

    fun hitsRock(
        shipBody: Body,
        rock: Rock,
    ) = touching(shipBody, hullPart, rock.rockBody, rock.rockPart, turned) ||
        (flameLit && touching(shipBody, flamePart, rock.rockBody, rock.rockPart, turned))

    fun hitsSaucer(
        shipBody: Body,
        saucer: Saucer,
    ) = saucer.saucerCollision.touches(saucer.saucerBody, shipBody, hullPart, turned) ||
        (flameLit && saucer.saucerCollision.touches(saucer.saucerBody, shipBody, flamePart, turned))
}
